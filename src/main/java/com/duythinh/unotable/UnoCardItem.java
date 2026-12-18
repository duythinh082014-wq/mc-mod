package com.duythinh.unotable;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class UnoCardItem extends Item {
	public static final String NBT_VALUE = "UnoValue";
	public static final String NBT_CHOSEN_COLOR = "ChosenColor";
	private static final String[] COLOR_ORDER = {"red", "yellow", "green", "blue"};

	private final String cardColor;

	public UnoCardItem(String cardColor, Settings settings) {
		super(settings);
		this.cardColor = cardColor;
	}

	public String getCardColor() {
		return cardColor;
	}

	public static ItemStack createCard(Item item, String value, @Nullable String chosenColor) {
		ItemStack stack = new ItemStack(item);
		NbtCompound nbt = stack.getOrCreateNbt();
		nbt.putString(NBT_VALUE, value);
		if (chosenColor != null) {
			nbt.putString(NBT_CHOSEN_COLOR, chosenColor);
		}
		return stack;
	}

	public static String getValue(ItemStack stack) {
		NbtCompound nbt = stack.getNbt();
		if (nbt != null && nbt.contains(NBT_VALUE)) {
			return nbt.getString(NBT_VALUE);
		}
		if (stack.getItem() instanceof UnoCardItem card && "wild".equals(card.getCardColor())) {
			return "wild";
		}
		return "0";
	}

	public static String getEffectiveColor(ItemStack stack) {
		if (!(stack.getItem() instanceof UnoCardItem card)) {
			return "red";
		}
		if ("wild".equals(card.getCardColor())) {
			NbtCompound nbt = stack.getNbt();
			if (nbt != null && nbt.contains(NBT_CHOSEN_COLOR)) {
				return nbt.getString(NBT_CHOSEN_COLOR);
			}
			return "red";
		}
		return card.getCardColor();
	}

	public static String formatColorVi(String color) {
		return switch (color) {
			case "red" -> "Đỏ";
			case "yellow" -> "Vàng";
			case "green" -> "Xanh lá";
			case "blue" -> "Xanh dương";
			default -> "Đổi màu";
		};
	}

	public static Formatting getFormatting(String color) {
		return switch (color) {
			case "red" -> Formatting.RED;
			case "yellow" -> Formatting.YELLOW;
			case "green" -> Formatting.GREEN;
			case "blue" -> Formatting.AQUA;
			default -> Formatting.LIGHT_PURPLE;
		};
	}

	public static String formatValueVi(String value) {
		return switch (value) {
			case "skip" -> "Cấm lượt";
			case "reverse" -> "Đảo chiều";
			case "draw2" -> "+2";
			case "draw4" -> "Đổi màu +4";
			case "wild" -> "Đổi màu";
			default -> value;
		};
	}

	@Override
	public Text getName(ItemStack stack) {
		String val = getValue(stack);
		if ("wild".equals(cardColor)) {
			String chosen = getEffectiveColor(stack);
			return Text.literal("UNO " + formatValueVi(val))
					.formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD)
					.append(Text.literal(" [" + formatColorVi(chosen) + "]").formatted(getFormatting(chosen)));
		}
		return Text.literal("UNO " + formatColorVi(cardColor) + " - " + formatValueVi(val))
				.formatted(getFormatting(cardColor), Formatting.BOLD);
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		ItemStack stack = user.getStackInHand(hand);
		if ("wild".equals(cardColor)) {
			if (!world.isClient) {
				String current = getEffectiveColor(stack);
				int idx = 0;
				for (int i = 0; i < COLOR_ORDER.length; i++) {
					if (COLOR_ORDER[i].equals(current)) {
						idx = (i + 1) % COLOR_ORDER.length;
						break;
					}
				}
				String next = COLOR_ORDER[idx];
				stack.getOrCreateNbt().putString(NBT_CHOSEN_COLOR, next);
				world.playSound(null, user.getBlockPos(), SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 0.7f, 1.2f);
				user.sendMessage(
						Text.literal("Đã chọn màu: ")
								.formatted(Formatting.WHITE)
								.append(Text.literal(formatColorVi(next)).formatted(getFormatting(next), Formatting.BOLD)),
						true
				);
			}
			return TypedActionResult.success(stack, world.isClient());
		}
		return TypedActionResult.pass(stack);
	}

	@Override
	public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
		tooltip.add(Text.literal("Chuột phải vào Bàn UNO để đánh lá này").formatted(Formatting.GRAY));
		if ("wild".equals(cardColor)) {
			tooltip.add(Text.literal("Chuột phải ra ngoài để đổi màu chọn trước").formatted(Formatting.GOLD));
		}
	}
}
