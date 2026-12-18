package com.duythinh.unotable;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class UnoDeckItem extends Item {
	public UnoDeckItem(Settings settings) {
		super(settings);
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		ItemStack held = user.getStackInHand(hand);
		if (!world.isClient) {
			int count = user.isSneaking() ? 7 : 1;
			for (int i = 0; i < count; i++) {
				ItemStack drawn = UnoTableMod.createRandomCard(world.random, false);
				if (!user.getInventory().insertStack(drawn)) {
					user.dropItem(drawn, false);
				}
			}
			world.playSound(null, user.getBlockPos(), SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, 0.9f, 1.15f);
			user.sendMessage(
					Text.literal(count == 7 ? "Đã rút 7 lá bài khởi đầu!" : "Đã rút 1 lá bài UNO!")
							.formatted(Formatting.GREEN),
					true
			);
		}
		return TypedActionResult.success(held, world.isClient());
	}

	@Override
	public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
		tooltip.add(Text.literal("Chuột phải: Rút 1 lá bài").formatted(Formatting.GRAY));
		tooltip.add(Text.literal("Shift + Chuột phải: Rút 7 lá").formatted(Formatting.GRAY));
		tooltip.add(Text.literal("Đánh vào Bàn UNO: Bắt đầu ván mới").formatted(Formatting.YELLOW));
	}
}
