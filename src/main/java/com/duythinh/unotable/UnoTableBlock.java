package com.duythinh.unotable;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public class UnoTableBlock extends BlockWithEntity {
	public UnoTableBlock(Settings settings) {
		super(settings);
	}

	@Nullable
	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new UnoTableBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
		return checkType(type, UnoTableMod.UNO_TABLE_BLOCK_ENTITY, UnoTableBlockEntity::tick);
	}

	@Override
	public BlockRenderType getRenderType(BlockState state) {
		return BlockRenderType.MODEL;
	}

	@Override
	public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		if (world.isClient) {
			return ActionResult.SUCCESS;
		}

		BlockEntity be = world.getBlockEntity(pos);
		if (!(be instanceof UnoTableBlockEntity table)) {
			return ActionResult.PASS;
		}

		ItemStack held = player.getStackInHand(hand);

		// Empty hand + Shift -> open AI Bot difficulty menu anytime
		if (held.isEmpty() && player.isSneaking() && player instanceof ServerPlayerEntity serverPlayer) {
			PacketByteBuf buf = PacketByteBufs.create();
			buf.writeBlockPos(pos);
			buf.writeInt(table.getBotDifficulty());
			ServerPlayNetworking.send(serverPlayer, UnoTableMod.OPEN_BOT_MENU_PACKET, buf);
			return ActionResult.SUCCESS;
		}

		// Turn lock while Bot is thinking/animating
		if (table.isBotActive() && !table.isPlayerTurn()) {
			player.sendMessage(Text.literal("Đang tới lượt Bot! Chờ chút nhé...").formatted(Formatting.YELLOW), true);
			return ActionResult.FAIL;
		}

		// Empty hand -> draw 1 card; if playable, open Play-or-Keep GUI prompt!
		if (held.isEmpty()) {
			ItemStack drawn = UnoTableMod.createRandomCard(world.random, false);
			if (!player.getInventory().insertStack(drawn)) {
				player.dropItem(drawn, false);
			}
			world.playSound(null, pos, SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, 0.9f, 1.2f);

			boolean isPlayable = isCardLegalOnTable(table, drawn);
			if (isPlayable && player instanceof ServerPlayerEntity serverPlayer && table.getPendingDraw() == 0) {
				table.setLastDrawnCard(drawn);
				UnoTableBlockEntity.sendPrompt(serverPlayer, pos, "drawn_playable", drawn, 0);
			} else {
				player.sendMessage(Text.literal("Đã rút: ").append(drawn.getName()), true);
				if (table.isBotActive()) {
					table.startBotThinking(32);
				}
			}
			return ActionResult.SUCCESS;
		}

		// Holding UNO Deck -> start fresh round
		if (held.getItem() instanceof UnoDeckItem && player instanceof ServerPlayerEntity serverPlayer) {
			ItemStack starter = UnoTableMod.createRandomCard(world.random, true);
			float yaw = (world.random.nextFloat() - 0.5f) * 30.0f;
			table.setTopCard(starter, UnoCardItem.getEffectiveColor(starter), yaw);
			table.setPendingDraw(0);
			table.setPlayerTurn(true);
			table.setLastAction("Lá mở màn: " + UnoCardItem.formatShort(starter));
			if (table.isBotActive()) {
				table.startBotMatch(serverPlayer, table.getBotDifficulty());
				table.setTopCard(starter, UnoCardItem.getEffectiveColor(starter), yaw);
			}
			world.playSound(null, pos, SoundEvents.ENTITY_ITEM_FRAME_PLACE, SoundCategory.BLOCKS, 1.0f, 1.1f);
			broadcastMajor(world, pos,
					Text.literal("[UNO] Bắt đầu ván mới! Lá mở màn: ").formatted(Formatting.GOLD).append(starter.getName()));
			return ActionResult.SUCCESS;
		}

		// Holding an UNO Card
		if (held.getItem() instanceof UnoCardItem) {
			String playColor = UnoCardItem.getCardColor(held);
			String playValue = UnoCardItem.getValue(held);

			// Strict stacking rule check if pendingDraw > 0
			if (table.getPendingDraw() > 0) {
				String topVal = UnoCardItem.getValue(table.getTopCard());
				boolean validCounter = ("draw2".equals(topVal) && ("draw2".equals(playValue) || "draw4".equals(playValue)))
						|| ("draw4".equals(topVal) && "draw4".equals(playValue));
				if (!validCounter) {
					player.sendMessage(
							Text.literal("Đang bị +" + table.getPendingDraw() + "! Phải chặn bằng "
									+ ("draw4".equals(topVal) ? "+4" : "+2 / +4") + " hoặc tay không rút bài!")
									.formatted(Formatting.RED, Formatting.BOLD),
							true
					);
					return ActionResult.FAIL;
				}
			}

			// Wild / Wild +4 -> open Color Picker GUI!
			if ("wild".equals(playColor)) {
				if (player instanceof ServerPlayerEntity serverPlayer) {
					PacketByteBuf buf = PacketByteBufs.create();
					buf.writeBlockPos(pos);
					buf.writeBoolean(hand == Hand.MAIN_HAND);
					buf.writeString(playValue);
					ServerPlayNetworking.send(serverPlayer, UnoTableMod.OPEN_COLOR_PICKER_PACKET, buf);
				}
				return ActionResult.SUCCESS;
			}

			if (!isCardLegalOnTable(table, held)) {
				String activeColor = table.getActiveColor();
				String topValue = UnoCardItem.getValue(table.getTopCard());
				player.sendMessage(
						Text.literal("Không hợp lệ! Cần màu ").formatted(Formatting.RED)
								.append(Text.literal(UnoCardItem.formatColorVi(activeColor))
										.formatted(UnoCardItem.getFormatting(activeColor), Formatting.BOLD))
								.append(Text.literal(" hoặc lá ").formatted(Formatting.RED))
								.append(Text.literal(UnoCardItem.formatValueVi(topValue)).formatted(Formatting.WHITE, Formatting.BOLD)),
						true
				);
				world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 0.7f, 0.7f);
				return ActionResult.FAIL;
			}

			ItemStack played = held.copy();
			played.setCount(1);
			if (!player.getAbilities().creativeMode) {
				held.decrement(1);
			}
			applyPlayerPlay(world, pos, table, player, played, playColor, playValue);
			return ActionResult.SUCCESS;
		}

		return ActionResult.PASS;
	}

	public static boolean isCardLegalOnTable(UnoTableBlockEntity table, ItemStack card) {
		if (!table.hasCard()) return true;
		String cColor = UnoCardItem.getCardColor(card);
		String cVal = UnoCardItem.getValue(card);
		String topVal = UnoCardItem.getValue(table.getTopCard());
		if (table.getPendingDraw() > 0) {
			if ("draw2".equals(topVal)) return "draw2".equals(cVal) || "draw4".equals(cVal);
			if ("draw4".equals(topVal)) return "draw4".equals(cVal);
			return false;
		}
		return "wild".equals(cColor) || cColor.equals(table.getActiveColor()) || cVal.equals(topVal);
	}

	public static void applyPlayerPlay(World world, BlockPos pos, UnoTableBlockEntity table, PlayerEntity player,
									   ItemStack played, String activeColor, String playValue) {
		float yaw = (world.random.nextFloat() - 0.5f) * 38.0f;
		table.setTopCard(played, activeColor, yaw);
		world.playSound(null, pos, SoundEvents.ENTITY_ITEM_FRAME_PLACE, SoundCategory.BLOCKS, 1.0f, 1.0f + world.random.nextFloat() * 0.2f);

		boolean skipBot = false;
		String actionNote = "Bạn đánh: " + UnoCardItem.formatShort(played);

		if ("draw2".equals(playValue)) {
			table.setPendingDraw(table.getPendingDraw() + 2);
			actionNote = "Cộng dồn +" + table.getPendingDraw() + "!";
			world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.BLOCKS, 1.0f, 1.4f);
		} else if ("draw4".equals(playValue)) {
			table.setPendingDraw(table.getPendingDraw() + 4);
			actionNote = "Cộng dồn +" + table.getPendingDraw() + "!";
			world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.BLOCKS, 1.0f, 1.6f);
		} else if ("skip".equals(playValue) || "reverse".equals(playValue)) {
			skipBot = true;
			actionNote = table.isBotActive() ? "Cấm lượt Bot! Tới lượt bạn!" : UnoCardItem.formatShort(played);
		}

		table.setLastAction(actionNote);
		player.sendMessage(Text.literal(actionNote).formatted(Formatting.GOLD), true);

		int remaining = countPlayerUnoCards(player);
		if (remaining == 1 && !player.getAbilities().creativeMode) {
			broadcastMajor(world, pos,
					Text.literal("⚠ [UNO] " + player.getName().getString() + " HÔ UNO! (Chỉ còn 1 lá!)").formatted(Formatting.YELLOW, Formatting.BOLD));
		} else if (remaining == 0 && !player.getAbilities().creativeMode && table.isBotActive()) {
			world.playSound(null, pos, SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.BLOCKS, 1.0f, 1.2f);
			broadcastMajor(world, pos,
					Text.literal("★ [UNO] CHÚC MỪNG " + player.getName().getString() + " ĐÃ CHIẾN THẮNG!").formatted(Formatting.GREEN, Formatting.BOLD));
			table.setPendingDraw(0);
			table.setPlayerTurn(true);
			return;
		}

		if (table.isBotActive()) {
			if (skipBot) {
				table.setPlayerTurn(true);
			} else {
				table.startBotThinking(38); // ~1.9s realistic thinking pace!
			}
		}
	}

	public static int findCounterSlot(PlayerEntity player, String topVal) {
		for (int i = 0; i < player.getInventory().size(); i++) {
			ItemStack s = player.getInventory().getStack(i);
			if (!(s.getItem() instanceof UnoCardItem)) continue;
			String v = UnoCardItem.getValue(s);
			if ("draw2".equals(topVal) && ("draw2".equals(v) || "draw4".equals(v))) return i;
			if ("draw4".equals(topVal) && "draw4".equals(v)) return i;
		}
		return -1;
	}

	public static int findPlayableCardSlot(PlayerEntity player, UnoTableBlockEntity table, String col, String val) {
		for (int i = 0; i < player.getInventory().size(); i++) {
			ItemStack s = player.getInventory().getStack(i);
			if (s.getItem() instanceof UnoCardItem && col.equals(UnoCardItem.getCardColor(s)) && val.equals(UnoCardItem.getValue(s))) {
				return i;
			}
		}
		return -1;
	}

	public static int findExactCardSlot(PlayerEntity player, ItemStack target) {
		if (target.isEmpty()) return -1;
		String tCol = UnoCardItem.getCardColor(target);
		String tVal = UnoCardItem.getValue(target);
		for (int i = 0; i < player.getInventory().size(); i++) {
			ItemStack s = player.getInventory().getStack(i);
			if (s.getItem() instanceof UnoCardItem && tCol.equals(UnoCardItem.getCardColor(s)) && tVal.equals(UnoCardItem.getValue(s))) {
				return i;
			}
		}
		return -1;
	}

	public static int countPlayerUnoCards(PlayerEntity player) {
		int total = 0;
		for (int i = 0; i < player.getInventory().size(); i++) {
			ItemStack s = player.getInventory().getStack(i);
			if (s.getItem() instanceof UnoCardItem) {
				total += s.getCount();
			}
		}
		return total;
	}

	public static void broadcastMajor(World world, BlockPos pos, Text message) {
		for (PlayerEntity p : world.getPlayers()) {
			if (p.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 24 * 24) {
				p.sendMessage(message, false);
			}
		}
	}
}
