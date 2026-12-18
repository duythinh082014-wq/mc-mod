package com.duythinh.unotable;

import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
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

import java.util.List;

public class UnoTableBlock extends BlockWithEntity {
	public UnoTableBlock(Settings settings) {
		super(settings);
	}

	@Nullable
	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new UnoTableBlockEntity(pos, state);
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

		// Empty hand: Shift+Right-Click clears table; Right-Click draws 1 card
		if (held.isEmpty()) {
			if (player.isSneaking()) {
				table.clearTable();
				world.playSound(null, pos, SoundEvents.ENTITY_ITEM_FRAME_REMOVE_ITEM, SoundCategory.BLOCKS, 0.9f, 1.0f);
				broadcastNearby(world, pos, Text.literal("[UNO] Đã dọn bàn! Sẵn sàng ván mới.").formatted(Formatting.YELLOW));
			} else {
				ItemStack drawn = UnoTableMod.createRandomCard(world.random, false);
				if (!player.getInventory().insertStack(drawn)) {
					player.dropItem(drawn, false);
				}
				world.playSound(null, pos, SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, 0.9f, 1.2f);
				player.sendMessage(Text.literal("Đã rút: ").append(drawn.getName()), true);
			}
			return ActionResult.SUCCESS;
		}

		// Holding UNO Deck: start a new game with a starter number card
		if (held.getItem() instanceof UnoDeckItem) {
			ItemStack starter = UnoTableMod.createRandomCard(world.random, true);
			String starterColor = UnoCardItem.getEffectiveColor(starter);
			float yaw = (world.random.nextFloat() - 0.5f) * 35.0f;
			table.setTopCard(starter, starterColor, yaw);
			world.playSound(null, pos, SoundEvents.ENTITY_ITEM_FRAME_PLACE, SoundCategory.BLOCKS, 1.0f, 1.1f);
			broadcastNearby(world, pos,
					Text.literal("[UNO] Bắt đầu ván mới! Lá mở màn: ").formatted(Formatting.GOLD)
							.append(starter.getName())
			);
			return ActionResult.SUCCESS;
		}

		// Holding an UNO Card: validate rule and play onto table
		if (held.getItem() instanceof UnoCardItem cardItem) {
			String playColor = cardItem.getCardColor();
			String playValue = UnoCardItem.getValue(held);
			boolean isWild = "wild".equals(playColor);

			if (table.hasCard() && !isWild) {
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

			String newActiveColor = isWild ? UnoCardItem.getEffectiveColor(played) : playColor;
			float yaw = (world.random.nextFloat() - 0.5f) * 40.0f;
			table.setTopCard(played, newActiveColor, yaw);
			world.playSound(null, pos, SoundEvents.ENTITY_ITEM_FRAME_PLACE, SoundCategory.BLOCKS, 1.0f, 1.0f + (world.random.nextFloat() * 0.2f));

			String suffix = switch (playValue) {
				case "draw2" -> " (+2! Người kế tiếp rút 2 lá!)";
				case "draw4" -> " (+4! Người kế tiếp rút 4 lá!)";
				case "skip" -> " (Cấm lượt!)";
				case "reverse" -> " (Đảo chiều!)";
				default -> "";
			};

			if ("draw2".equals(playValue) || "draw4".equals(playValue)) {
				world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.BLOCKS, 1.0f, 1.5f);
			}

			broadcastNearby(world, pos,
					Text.literal("[UNO] " + player.getName().getString() + " đánh: ").formatted(Formatting.WHITE)
							.append(played.getName())
							.append(Text.literal(suffix).formatted(Formatting.GOLD))
			);
			return ActionResult.SUCCESS;
		}

		return ActionResult.PASS;
	}

	private void broadcastNearby(World world, BlockPos pos, Text message) {
		List<? extends PlayerEntity> players = world.getPlayers();
		for (PlayerEntity p : players) {
			if (p.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 20 * 20) {
				p.sendMessage(message, false);
			}
		}
	}
}
