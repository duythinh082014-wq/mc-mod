package com.duythinh.unotable;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;

public class UnoTableMod implements ModInitializer {
	public static final String MOD_ID = "uno-table-mod";

	public static final Block UNO_TABLE = Registry.register(
			Registries.BLOCK,
			new Identifier(MOD_ID, "uno_table"),
			new UnoTableBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).strength(1.5f).nonOpaque())
	);

	public static final Item UNO_TABLE_ITEM = Registry.register(
			Registries.ITEM,
			new Identifier(MOD_ID, "uno_table"),
			new BlockItem(UNO_TABLE, new FabricItemSettings())
	);

	public static final BlockEntityType<UnoTableBlockEntity> UNO_TABLE_BLOCK_ENTITY = Registry.register(
			Registries.BLOCK_ENTITY_TYPE,
			new Identifier(MOD_ID, "uno_table"),
			FabricBlockEntityTypeBuilder.create(UnoTableBlockEntity::new, UNO_TABLE).build()
	);

	public static final Item UNO_DECK = Registry.register(
			Registries.ITEM,
			new Identifier(MOD_ID, "uno_deck"),
			new UnoDeckItem(new FabricItemSettings().maxCount(1))
	);

	public static final Item UNO_CARD_RED = Registry.register(
			Registries.ITEM,
			new Identifier(MOD_ID, "uno_card_red"),
			new UnoCardItem("red", new FabricItemSettings().maxCount(16))
	);

	public static final Item UNO_CARD_YELLOW = Registry.register(
			Registries.ITEM,
			new Identifier(MOD_ID, "uno_card_yellow"),
			new UnoCardItem("yellow", new FabricItemSettings().maxCount(16))
	);

	public static final Item UNO_CARD_GREEN = Registry.register(
			Registries.ITEM,
			new Identifier(MOD_ID, "uno_card_green"),
			new UnoCardItem("green", new FabricItemSettings().maxCount(16))
	);

	public static final Item UNO_CARD_BLUE = Registry.register(
			Registries.ITEM,
			new Identifier(MOD_ID, "uno_card_blue"),
			new UnoCardItem("blue", new FabricItemSettings().maxCount(16))
	);

	public static final Item UNO_CARD_WILD = Registry.register(
			Registries.ITEM,
			new Identifier(MOD_ID, "uno_card_wild"),
			new UnoCardItem("wild", new FabricItemSettings().maxCount(16))
	);

	public static final RegistryKey<ItemGroup> UNO_GROUP_KEY = RegistryKey.of(
			RegistryKeys.ITEM_GROUP,
			new Identifier(MOD_ID, "uno_group")
	);

	@Override
	public void onInitialize() {
		Registry.register(
				Registries.ITEM_GROUP,
				UNO_GROUP_KEY,
				FabricItemGroup.builder()
						.icon(() -> new ItemStack(UNO_DECK))
						.displayName(Text.literal("UNO Table Mod"))
						.entries((context, entries) -> {
							entries.add(UNO_TABLE_ITEM);
							entries.add(UNO_DECK);
							entries.add(UnoCardItem.createCard(UNO_CARD_RED, "7", null));
							entries.add(UnoCardItem.createCard(UNO_CARD_YELLOW, "skip", null));
							entries.add(UnoCardItem.createCard(UNO_CARD_GREEN, "reverse", null));
							entries.add(UnoCardItem.createCard(UNO_CARD_BLUE, "draw2", null));
							entries.add(UnoCardItem.createCard(UNO_CARD_WILD, "wild", "red"));
							entries.add(UnoCardItem.createCard(UNO_CARD_WILD, "draw4", "blue"));
						})
						.build()
		);
	}

	public static ItemStack createRandomCard(Random random, boolean numbersOnly) {
		String[] colors = {"red", "yellow", "green", "blue"};
		if (!numbersOnly && random.nextInt(14) == 0) {
			String wildVal = random.nextBoolean() ? "wild" : "draw4";
			String defaultChosen = colors[random.nextInt(colors.length)];
			return UnoCardItem.createCard(UNO_CARD_WILD, wildVal, defaultChosen);
		}

		String color = colors[random.nextInt(colors.length)];
		Item item = switch (color) {
			case "red" -> UNO_CARD_RED;
			case "yellow" -> UNO_CARD_YELLOW;
			case "green" -> UNO_CARD_GREEN;
			default -> UNO_CARD_BLUE;
		};

		if (numbersOnly) {
			return UnoCardItem.createCard(item, String.valueOf(random.nextInt(10)), null);
		}

		int roll = random.nextInt(13);
		String value = switch (roll) {
			case 10 -> "skip";
			case 11 -> "reverse";
			case 12 -> "draw2";
			default -> String.valueOf(roll);
		};
		return UnoCardItem.createCard(item, value, null);
	}
}
