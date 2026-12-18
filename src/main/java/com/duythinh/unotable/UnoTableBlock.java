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

		// Empty hand: Shift+Right-Click opens AI Bot difficulty menu; Right-Click draws 1 card
		if (held.isEmpty()) {
			if (player.isSneaking() && player instanceof ServerPlayerEntity serverPlayer) {
				PacketByteBuf buf = PacketByteBufs.create();
				buf.writeBlockPos(pos);
				buf.writeInt(table.getBotDifficulty());
				ServerPlayNetworking.send(serverPlayer, UnoTableMod.OPEN_BOT_MENU_PACKET, buf);
			} else {
				ItemStack drawn = UnoTableMod.createRandomCard(world.random, false);
				if (!player.getInventory().insertStack(drawn)) {
					player.dropItem(drawn, false);
				}
				world.playSound(null, pos, SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, 0.9f, 1.2f);
				player.sendMessage(Text.literal("Đã rút: ").append(drawn.getName()), true);
				if (table.isBotActive()) {
					table.scheduleBotTurn(24);
				}
			}
			return ActionResult.SUCCESS;
		}

		// Holding UNO Deck: start a new round
		if (held.getItem() instanceof UnoDeckItem) {
			ItemStack starter = UnoTableMod.createRandomCard(world.random, true);
			String starterColor = UnoCardItem.getEffectiveColor(starter);
			float yaw = (world.random.nextFloat() - 0.5f) * 35.0f;
			table.setTopCard(starter, starterColor, yaw);
			if (table.isBotActive()) {
				table.startBotMatch(player, table.getBotDifficulty());
			}
			world.playSound(null, pos, SoundEvents.ENTITY_ITEM_FRAME_PLACE, SoundCategory.BLOCKS, 1.0f, 1.1f);
			broadcastNearby(world, pos,
					Text.literal("[UNO] Bắt đầu ván mới! Lá mở màn: ").formatted(Formatting.GOLD)
							.append(starter.getName())
			);
			return ActionResult.SUCCESS;
		}

		// Holding an UNO Card
		if (held.getItem() instanceof UnoCardItem) {
			String playColor = UnoCardItem.getCardColor(held);
			String playValue = UnoCardItem.getValue(held);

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

			// Validate regular card rule
			if (table.hasCard()) {
				String activeColor = table.getActiveColor();
				String topValue = UnoCardItem.getValue(table.getTopCard());
				if (!playColor.equals(activeColor) && !playValue.equals(topValue)) {
					player.sendMessage(
							Text.literal("Không hợp lệ! Cần màu ")
									.formatted(Formatting.RED)
									.append(Text.literal(UnoCardItem.formatColorVi(activeColor))
											.formatted(UnoCardItem.getFormatting(activeColor), Formatting.BOLD))
									.append(Text.literal(" hoặc lá ").formatted(Formatting.RED))
									.append(Text.literal(UnoCardItem.formatValueVi(topValue)).formatted(Formatting.WHITE, Formatting.BOLD)),
							true
					);
					world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 0.7f, 0.7f);
					return ActionResult.FAIL;
				}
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

	public static void applyPlayerPlay(World world, BlockPos pos, UnoTableBlockEntity table, PlayerEntity player,
									   ItemStack played, String activeColor, String playValue) {
		float yaw = (world.random.nextFloat() - 0.5f) * 40.0f;
		table.setTopCard(played, activeColor, yaw);
		world.playSound(null, pos, SoundEvents.ENTITY_ITEM_FRAME_PLACE, SoundCategory.BLOCKS, 1.0f, 1.0f + world.random.nextFloat() * 0.2f);

		String suffix = "";
		boolean skipBot = false;
		if ("draw2".equals(playValue)) {
			if (table.isBotActive()) {
				table.botDrawCards(2);
				suffix = " (+2! Bot bị rút 2 lá!)";
			} else {
				suffix = " (+2! Người kế tiếp rút 2 lá!)";
			}
			world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.BLOCKS, 1.0f, 1.4f);
		} else if ("draw4".equals(playValue)) {
			if (table.isBotActive()) {
				table.botDrawCards(4);
				suffix = " (+4! Bot bị rút 4 lá!)";
			} else {
				suffix = " (+4! Người kế tiếp rút 4 lá!)";
			}
			world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.BLOCKS, 1.0f, 1.6f);
		} else if ("skip".equals(playValue)) {
			suffix = table.isBotActive() ? " (Cấm lượt Bot! Bạn đánh tiếp!)" : " (Cấm lượt!)";
			skipBot = true;
		} else if ("reverse".equals(playValue)) {
			suffix = table.isBotActive() ? " (Đảo chiều! Bạn đánh tiếp!)" : " (Đảo chiều!)";
			skipBot = true;
		}

		broadcastNearby(world, pos,
				Text.literal("[UNO] " + player.getName().getString() + " đánh: ").formatted(Formatting.WHITE)
						.append(played.getName())
						.append(Text.literal(suffix).formatted(Formatting.GOLD))
		);

		int remaining = countPlayerUnoCards(player);
		if (remaining == 1 && !player.getAbilities().creativeMode) {
			broadcastNearby(world, pos,
					Text.literal("⚠ [UNO] " + player.getName().getString() + " HÔ UNO! (Chỉ còn 1 lá!)").formatted(Formatting.YELLOW, Formatting.BOLD));
		} else if (remaining == 0 && !player.getAbilities().creativeMode && table.isBotActive()) {
			world.playSound(null, pos, SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.BLOCKS, 1.0f, 1.2f);
			broadcastNearby(world, pos,
					Text.literal("★ [UNO] CHÚC MỪNG " + player.getName().getString() + " ĐÃ CHIẾN THẮNG!").formatted(Formatting.GREEN, Formatting.BOLD));
			return;
		}

		if (table.isBotActive() && !skipBot) {
			table.scheduleBotTurn(25);
		}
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

	public static void broadcastNearby(World world, BlockPos pos, Text message) {
		for (PlayerEntity p : world.getPlayers()) {
			if (p.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 24 * 24) {
				p.sendMessage(message, false);
			}
		}
	}
}
