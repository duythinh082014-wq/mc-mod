package com.duythinh.unotable;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class UnoCardItem extends Item {
	public static final String NBT_COLOR = "UnoColor";
	public static final String NBT_VALUE = "UnoValue";
	public static final String NBT_CHOSEN_COLOR = "ChosenColor";
	public static final String NBT_CMD = "CustomModelData";

	public UnoCardItem(Settings settings) {
		super(settings);
	}

	public static ItemStack createCard(String color, String value, @Nullable String chosenColor) {
		ItemStack stack = new ItemStack(UnoTableMod.UNO_CARD);
		NbtCompound nbt = stack.getOrCreateNbt();
		nbt.putString(NBT_COLOR, color);
		nbt.putString(NBT_VALUE, value);
		if (chosenColor != null && !chosenColor.isEmpty()) {
			nbt.putString(NBT_CHOSEN_COLOR, chosenColor);
		}
		nbt.putInt(NBT_CMD, getModelData(color, value, chosenColor));
		return stack;
	}

	public static String getCardColor(ItemStack stack) {
		NbtCompound nbt = stack.getNbt();
		return (nbt != null && nbt.contains(NBT_COLOR)) ? nbt.getString(NBT_COLOR) : "red";
	}

	public static String getValue(ItemStack stack) {
		NbtCompound nbt = stack.getNbt();
		return (nbt != null && nbt.contains(NBT_VALUE)) ? nbt.getString(NBT_VALUE) : "0";
	}

	public static String getEffectiveColor(ItemStack stack) {
		String color = getCardColor(stack);
		if ("wild".equals(color)) {
			NbtCompound nbt = stack.getNbt();
			return (nbt != null && nbt.contains(NBT_CHOSEN_COLOR)) ? nbt.getString(NBT_CHOSEN_COLOR) : "";
		}
		return color;
	}

	public static int getModelData(String color, String value, @Nullable String chosenColor) {
		if ("wild".equals(color)) {
			boolean isDraw4 = "draw4".equals(value);
			if (chosenColor == null || chosenColor.isEmpty()) return isDraw4 ? 7 : 2;
			return switch (chosenColor) {
				case "yellow" -> isDraw4 ? 8 : 3;
				case "red" -> isDraw4 ? 9 : 4;
				case "blue" -> isDraw4 ? 10 : 5;
				case "green" -> isDraw4 ? 11 : 6;
				default -> isDraw4 ? 7 : 2;
			};
		}
		int baseOffset = switch (color) {
			case "yellow" -> 12;
			case "red" -> 25;
			case "blue" -> 38;
			case "green" -> 51;
			default -> 25;
		};
		int valOffset = switch (value) {
			case "0" -> 0; case "1" -> 1; case "2" -> 2; case "3" -> 3; case "4" -> 4;
			case "5" -> 5; case "6" -> 6; case "7" -> 7; case "8" -> 8; case "9" -> 9;
			case "draw2" -> 10; case "skip" -> 11; case "reverse" -> 12;
			default -> 0;
		};
		return baseOffset + valOffset;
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

	public static String formatShort(ItemStack stack) {
		String color = getCardColor(stack);
		String val = getValue(stack);
		if ("wild".equals(color)) {
			String chosen = getEffectiveColor(stack);
			return formatValueVi(val) + (chosen.isEmpty() ? "" : " [" + formatColorVi(chosen) + "]");
		}
		return formatColorVi(color) + " " + formatValueVi(val);
	}

	@Override
	public Text getName(ItemStack stack) {
		String color = getCardColor(stack);
		String val = getValue(stack);
		if ("wild".equals(color)) {
			String chosen = getEffectiveColor(stack);
			if (!chosen.isEmpty()) {
				return Text.literal("UNO " + formatValueVi(val))
						.formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD)
						.append(Text.literal(" [" + formatColorVi(chosen) + "]").formatted(getFormatting(chosen), Formatting.BOLD));
			}
			return Text.literal("UNO " + formatValueVi(val)).formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD);
		}
		return Text.literal("UNO " + formatColorVi(color) + " - " + formatValueVi(val))
				.formatted(getFormatting(color), Formatting.BOLD);
	}

	@Override
	public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
		tooltip.add(Text.literal("Chuột phải vào Bàn UNO để đánh").formatted(Formatting.GRAY));
		if ("wild".equals(getCardColor(stack))) {
			tooltip.add(Text.literal("Sẽ mở bảng chọn màu khi đánh xuống bàn!").formatted(Formatting.GOLD));
		}
	}
}
