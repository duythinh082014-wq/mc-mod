package com.duythinh.unotable;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;

public class UnoTableMod implements ModInitializer {
	public static final String MOD_ID = "uno-table-mod";

	// Networking packets
	public static final Identifier OPEN_COLOR_PICKER_PACKET = new Identifier(MOD_ID, "open_color_picker");
	public static final Identifier PLAY_WILD_PACKET = new Identifier(MOD_ID, "play_wild");
	public static final Identifier OPEN_BOT_MENU_PACKET = new Identifier(MOD_ID, "open_bot_menu");
	public static final Identifier BOT_CONTROL_PACKET = new Identifier(MOD_ID, "bot_control");
	public static final Identifier OPEN_PROMPT_PACKET = new Identifier(MOD_ID, "open_prompt");
	public static final Identifier PROMPT_RESPONSE_PACKET = new Identifier(MOD_ID, "prompt_response");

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

	public static final Item UNO_CARD = Registry.register(
			Registries.ITEM,
			new Identifier(MOD_ID, "uno_card"),
			new UnoCardItem(new FabricItemSettings().maxCount(16))
	);

	public static final Item UNO_BACK = Registry.register(
			Registries.ITEM,
			new Identifier(MOD_ID, "uno_back"),
			new Item(new FabricItemSettings().maxCount(1))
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
							entries.add(UnoCardItem.createCard("wild", "wild", null));
							entries.add(UnoCardItem.createCard("wild", "draw4", null));
							entries.add(UnoCardItem.createCard("red", "7", null));
							entries.add(UnoCardItem.createCard("yellow", "skip", null));
							entries.add(UnoCardItem.createCard("green", "reverse", null));
							entries.add(UnoCardItem.createCard("blue", "draw2", null));
						})
						.build()
		);

		// Handle Wild / +4 color selection from client GUI
		ServerPlayNetworking.registerGlobalReceiver(PLAY_WILD_PACKET, (server, player, handler, buf, responseSender) -> {
			BlockPos pos = buf.readBlockPos();
			boolean isMainHand = buf.readBoolean();
			String chosenColor = buf.readString();
			server.execute(() -> {
				if (!("red".equals(chosenColor) || "yellow".equals(chosenColor) || "green".equals(chosenColor) || "blue".equals(chosenColor))) {
					return;
				}
				BlockEntity be = player.getWorld().getBlockEntity(pos);
				if (!(be instanceof UnoTableBlockEntity table)) {
					return;
				}
				Hand hand = isMainHand ? Hand.MAIN_HAND : Hand.OFF_HAND;
				ItemStack held = player.getStackInHand(hand);
				if (!(held.getItem() instanceof UnoCardItem) || !"wild".equals(UnoCardItem.getCardColor(held))) {
					// Fallback: search player inventory for matching wild card (when triggered from prompt GUI)
					int slot = UnoTableBlock.findPlayableCardSlot(player, table, "wild", "draw4");
					if (slot == -1) slot = UnoTableBlock.findPlayableCardSlot(player, table, "wild", "wild");
					if (slot == -1) return;
					held = player.getInventory().getStack(slot);
				}
				String value = UnoCardItem.getValue(held);
				if (!player.getAbilities().creativeMode) {
					held.decrement(1);
				}
				ItemStack played = UnoCardItem.createCard("wild", value, chosenColor);
				UnoTableBlock.applyPlayerPlay(player.getWorld(), pos, table, player, played, chosenColor, value);
			});
		});

		// Handle Solo Bot menu actions from client GUI
		ServerPlayNetworking.registerGlobalReceiver(BOT_CONTROL_PACKET, (server, player, handler, buf, responseSender) -> {
			BlockPos pos = buf.readBlockPos();
			int difficulty = buf.readInt(); // 0 = off/clear, 1 = Easy, 2 = Normal, 3 = Hard
			server.execute(() -> {
				BlockEntity be = player.getWorld().getBlockEntity(pos);
				if (!(be instanceof UnoTableBlockEntity table)) {
					return;
				}
				if (difficulty <= 0) {
					table.clearAll();
					player.getWorld().playSound(null, pos, SoundEvents.ENTITY_ITEM_FRAME_REMOVE_ITEM, SoundCategory.BLOCKS, 0.9f, 1.0f);
					UnoTableBlock.broadcastMajor(player.getWorld(), pos,
							Text.literal("[UNO] Đã dọn bàn và tắt Bot!").formatted(Formatting.YELLOW));
					return;
				}
				table.startBotMatch(player, difficulty);
				ItemStack starter = createRandomCard(player.getWorld().random, true);
				float yaw = (player.getWorld().random.nextFloat() - 0.5f) * 30.0f;
				table.setTopCard(starter, UnoCardItem.getEffectiveColor(starter), yaw);
				table.setLastAction("Ván mới — Tới lượt bạn!");
				player.getWorld().playSound(null, pos, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.BLOCKS, 1.0f, 1.1f);
				// Ensure player has 7 cards when starting a fresh solo match
				if (UnoTableBlock.countPlayerUnoCards(player) == 0) {
					for (int i = 0; i < 7; i++) {
						ItemStack c = createRandomCard(player.getWorld().random, false);
						if (!player.getInventory().insertStack(c)) {
							player.dropItem(c, false);
						}
					}
				}
				UnoTableBlock.broadcastMajor(player.getWorld(), pos,
						Text.literal("[UNO] Bắt đầu SOLO với Bot (").formatted(Formatting.GOLD)
								.append(Text.literal(UnoTableBlockEntity.getDifficultyName(difficulty)).formatted(Formatting.AQUA, Formatting.BOLD))
								.append(Text.literal(")! Lá mở màn: ").formatted(Formatting.GOLD))
								.append(starter.getName())
				);
			});
		});

		// Handle Play-or-Keep / Counter-or-Draw prompt responses from client GUI
		ServerPlayNetworking.registerGlobalReceiver(PROMPT_RESPONSE_PACKET, (server, player, handler, buf, responseSender) -> {
			BlockPos pos = buf.readBlockPos();
			String mode = buf.readString();
			boolean accept = buf.readBoolean();
			server.execute(() -> {
				BlockEntity be = player.getWorld().getBlockEntity(pos);
				if (!(be instanceof UnoTableBlockEntity table)) {
					return;
				}
				table.handlePromptResponse(player.getWorld(), pos, player, mode, accept);
			});
		});
	}

	/**
	 * Official 108-card UNO deck distribution:
	 * Per color (x4): 1x [0], 2x [1-9], 2x [Skip, Reverse, Draw2] = 25 * 4 = 100
	 * Wilds: 4x [Wild], 4x [Wild Draw4] = 8
	 * Total = 108 cards
	 */
	public static ItemStack createRandomCard(Random random, boolean numbersOnly) {
		String[] colors = {"red", "yellow", "green", "blue"};
		if (numbersOnly) {
			String color = colors[random.nextInt(4)];
			int num = random.nextInt(10);
			return UnoCardItem.createCard(color, String.valueOf(num), null);
		}

		int r = random.nextInt(108);
		if (r >= 100) {
			// 100..103 = Wild, 104..107 = Wild +4
			return UnoCardItem.createCard("wild", r < 104 ? "wild" : "draw4", null);
		}

		String color = colors[r / 25];
		int idx = r % 25;
		String value;
		if (idx == 0) {
			value = "0";
		} else if (idx <= 18) {
			value = String.valueOf(((idx - 1) / 2) + 1); // 1..9 (each twice)
		} else if (idx <= 20) {
			value = "skip";
		} else if (idx <= 22) {
			value = "reverse";
		} else {
			value = "draw2";
		}
		return UnoCardItem.createCard(color, value, null);
	}
}
