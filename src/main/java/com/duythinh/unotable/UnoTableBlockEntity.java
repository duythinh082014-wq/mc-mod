package com.duythinh.unotable;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class UnoTableBlockEntity extends BlockEntity {
	private ItemStack topCard = ItemStack.EMPTY;
	private String activeColor = "";
	private float cardYaw = 0.0f;

	// Official stacking penalty & turn state
	private int pendingDraw = 0;
	private boolean playerTurn = true;
	private String lastActionText = "";
	private ItemStack lastDrawnCard = ItemStack.EMPTY;

	// Solo AI Bot state
	private int botDifficulty = 0; // 0=Off, 1=Easy, 2=Normal, 3=Hard
	private final List<ItemStack> botHand = new ArrayList<>();
	@Nullable
	private UUID soloPlayerUuid = null;

	// Bot animation state (synced to client for smooth 3D arm & card animation)
	// 0 = idle, 1 = thinking, 2 = raising & playing card onto table, 3 = drawing card
	private int botAnimState = 0;
	private int botAnimTicks = 0;
	private int botAnimMaxTicks = 1;
	private ItemStack botPendingCard = ItemStack.EMPTY;
	private String botPendingColor = "";
	private boolean botContinueAfter = false;

	public UnoTableBlockEntity(BlockPos pos, BlockState state) {
		super(UnoTableMod.UNO_TABLE_BLOCK_ENTITY, pos, state);
	}

	public ItemStack getTopCard() { return topCard; }
	public String getActiveColor() { return activeColor; }
	public float getCardYaw() { return cardYaw; }
	public boolean hasCard() { return !topCard.isEmpty(); }
	public int getPendingDraw() { return pendingDraw; }
	public boolean isPlayerTurn() { return playerTurn; }
	public String getLastActionText() { return lastActionText; }
	public int getBotDifficulty() { return botDifficulty; }
	public int getBotCardCount() { return botHand.size(); }
	public boolean isBotActive() { return botDifficulty > 0; }
	public int getBotAnimState() { return botAnimState; }
	public int getBotAnimTicks() { return botAnimTicks; }
	public int getBotAnimMaxTicks() { return botAnimMaxTicks; }
	public ItemStack getBotPendingCard() { return botPendingCard; }

	public void setPendingDraw(int val) { this.pendingDraw = Math.max(0, val); sync(); }
	public void setPlayerTurn(boolean val) { this.playerTurn = val; sync(); }
	public void setLastAction(String text) { this.lastActionText = text; sync(); }
	public void setLastDrawnCard(ItemStack stack) { this.lastDrawnCard = stack.copy(); }

	public static String getDifficultyName(int diff) {
		return switch (diff) {
			case 1 -> "Dễ";
			case 2 -> "Thường";
			case 3 -> "Khó";
			default -> "Tắt";
		};
	}

	public void sync() {
		markDirty();
		if (world != null && !world.isClient) {
			world.updateListeners(pos, getCachedState(), getCachedState(), 3);
		}
	}

	public void setTopCard(ItemStack stack, String activeColor, float yaw) {
		this.topCard = stack.copy();
		this.topCard.setCount(1);
		this.activeColor = activeColor;
		this.cardYaw = yaw;
		sync();
	}

	public void startBotMatch(ServerPlayerEntity player, int difficulty) {
		this.botDifficulty = difficulty;
		this.soloPlayerUuid = player.getUuid();
		this.pendingDraw = 0;
		this.playerTurn = true;
		this.botAnimState = 0;
		this.botAnimTicks = 0;
		this.botPendingCard = ItemStack.EMPTY;
		this.lastDrawnCard = ItemStack.EMPTY;
		this.botHand.clear();
		if (world != null) {
			for (int i = 0; i < 7; i++) {
				this.botHand.add(UnoTableMod.createRandomCard(world.random, false));
			}
		}
		sync();
	}

	public void startBotThinking(int ticks) {
		if (!isBotActive()) return;
		this.playerTurn = false;
		this.botAnimState = 1;
		this.botAnimTicks = ticks;
		this.botAnimMaxTicks = ticks;
		this.botPendingCard = ItemStack.EMPTY;
		this.lastActionText = "Bot đang suy nghĩ...";
		sync();
	}

	public void clearAll() {
		this.topCard = ItemStack.EMPTY;
		this.activeColor = "";
		this.cardYaw = 0.0f;
		this.pendingDraw = 0;
		this.playerTurn = true;
		this.lastActionText = "";
		this.lastDrawnCard = ItemStack.EMPTY;
		this.botDifficulty = 0;
		this.botAnimState = 0;
		this.botAnimTicks = 0;
		this.botPendingCard = ItemStack.EMPTY;
		this.botHand.clear();
		this.soloPlayerUuid = null;
		sync();
	}

	public static void tick(World world, BlockPos pos, BlockState state, UnoTableBlockEntity table) {
		if (world.isClient || !table.isBotActive() || table.botAnimState == 0) {
			return;
		}
		table.botAnimTicks--;
		if (table.botAnimTicks > 0) {
			return;
		}

		if (table.botAnimState == 1) {
			// Thinking finished -> choose card and start visible play/draw animation!
			table.beginBotAction(world, pos);
		} else if (table.botAnimState == 2) {
			// Playing animation finished -> actually place card on table!
			table.commitBotPlay(world, pos);
		} else if (table.botAnimState == 3) {
			// Drawing animation finished -> return turn to player
			table.botAnimState = 0;
			table.playerTurn = true;
			table.sync();
		}
	}

	private void beginBotAction(World world, BlockPos pos) {
		if (botHand.isEmpty()) {
			botAnimState = 0;
			playerTurn = true;
			sync();
			return;
		}

		ServerPlayerEntity targetPlayer = getSoloPlayer(world);
		int playerCards = targetPlayer != null ? UnoTableBlock.countPlayerUnoCards(targetPlayer) : 5;
		String topValue = hasCard() ? UnoCardItem.getValue(topCard) : "";

		// Check legal moves (strict stacking rule when pendingDraw > 0!)
		List<Integer> legalIndices = new ArrayList<>();
		for (int i = 0; i < botHand.size(); i++) {
			ItemStack c = botHand.get(i);
			String cColor = UnoCardItem.getCardColor(c);
			String cVal = UnoCardItem.getValue(c);
			if (pendingDraw > 0) {
				if ("draw2".equals(topValue) && ("draw2".equals(cVal) || "draw4".equals(cVal))) {
					legalIndices.add(i);
				} else if ("draw4".equals(topValue) && "draw4".equals(cVal)) {
					legalIndices.add(i);
				}
			} else if (!hasCard() || "wild".equals(cColor) || cColor.equals(activeColor) || cVal.equals(topValue)) {
				legalIndices.add(i);
			}
		}

		// If facing a penalty stack, Bot decides whether to stack back or take penalty
		boolean shouldStack = !legalIndices.isEmpty() && (pendingDraw == 0 || switch (botDifficulty) {
			case 1 -> world.random.nextInt(10) < 4;
			case 2 -> world.random.nextInt(10) < 8;
			default -> true;
		});

		if (!shouldStack) {
			if (pendingDraw > 0) {
				int drawCount = pendingDraw;
				for (int i = 0; i < drawCount; i++) {
					botHand.add(UnoTableMod.createRandomCard(world.random, false));
				}
				pendingDraw = 0;
				lastActionText = "Bot nhận phạt +" + drawCount + " lá!";
				if (targetPlayer != null) {
					targetPlayer.sendMessage(Text.literal("Bot không chặn được — phải rút +" + drawCount + " lá!").formatted(Formatting.GREEN), true);
				}
			} else {
				botHand.add(UnoTableMod.createRandomCard(world.random, false));
				lastActionText = "Bot rút 1 lá";
				if (targetPlayer != null) {
					targetPlayer.sendMessage(Text.literal("Bot rút 1 lá • Tới lượt bạn!").formatted(Formatting.AQUA), true);
				}
			}
			world.playSound(null, pos, SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.BLOCKS, 0.9f, 0.95f);
			this.botAnimState = 3; // draw animation
			this.botAnimTicks = 18;
			this.botAnimMaxTicks = 18;
			this.botPendingCard = ItemStack.EMPTY;
			sync();
			return;
		}

		int chosenIdx = pickBotCardIndex(legalIndices, playerCards, world);
		ItemStack rawCard = botHand.remove(chosenIdx);
		String cColor = UnoCardItem.getCardColor(rawCard);
		String cVal = UnoCardItem.getValue(rawCard);
		boolean isWild = "wild".equals(cColor);

		this.botPendingColor = isWild ? pickBestColorForBot(world) : cColor;
		this.botPendingCard = isWild ? UnoCardItem.createCard("wild", cVal, this.botPendingColor) : rawCard;
		this.botContinueAfter = ("skip".equals(cVal) || "reverse".equals(cVal));
		this.botAnimState = 2; // lift & slam card animation (1.1s = 22 ticks)
		this.botAnimTicks = 22;
		this.botAnimMaxTicks = 22;
		this.lastActionText = "Bot đang đánh...";
		sync();
	}

	private void commitBotPlay(World world, BlockPos pos) {
		ItemStack played = botPendingCard;
		String newColor = botPendingColor;
		String cVal = UnoCardItem.getValue(played);
		this.botPendingCard = ItemStack.EMPTY;

		float yaw = (world.random.nextFloat() - 0.5f) * 38.0f;
		setTopCard(played, newColor, yaw);
		world.playSound(null, pos, SoundEvents.ENTITY_ITEM_FRAME_PLACE, SoundCategory.BLOCKS, 1.0f, 0.95f + world.random.nextFloat() * 0.2f);

		ServerPlayerEntity targetPlayer = getSoloPlayer(world);
		this.lastActionText = "Bot đánh: " + UnoCardItem.formatShort(played);

		if (botHand.size() == 1) {
			UnoTableBlock.broadcastMajor(world, pos,
					Text.literal("⚠ [UNO Bot] UNO! Bot chỉ còn 1 lá!").formatted(Formatting.RED, Formatting.BOLD));
		} else if (botHand.isEmpty()) {
			world.playSound(null, pos, SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.BLOCKS, 1.0f, 0.8f);
			UnoTableBlock.broadcastMajor(world, pos,
					Text.literal("★ [UNO] BOT (" + getDifficultyName(botDifficulty) + ") ĐÃ THẮNG! Shift + Chuột phải bàn để chơi lại.").formatted(Formatting.RED, Formatting.BOLD));
			this.botAnimState = 0;
			this.playerTurn = true;
			this.pendingDraw = 0;
			sync();
			return;
		}

		// Handle +2 / +4 stacking against the player (ASK before dumping cards!)
		if ("draw2".equals(cVal) || "draw4".equals(cVal)) {
			int add = "draw4".equals(cVal) ? 4 : 2;
			this.pendingDraw += add;
			world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.BLOCKS, 1.0f, "draw4".equals(cVal) ? 1.6f : 1.4f);

			if (targetPlayer != null) {
				int counterSlot = UnoTableBlock.findCounterSlot(targetPlayer, cVal);
				if (counterSlot != -1) {
					ItemStack counterCard = targetPlayer.getInventory().getStack(counterSlot).copy();
					counterCard.setCount(1);
					String mode = "draw4".equals(cVal) ? "counter_draw4" : "counter_draw2";
					this.botAnimState = 0;
					this.playerTurn = true;
					this.lastActionText = "Cộng dồn +" + pendingDraw + "! Đang chờ bạn chặn...";
					sync();
					sendPrompt(targetPlayer, pos, mode, counterCard, this.pendingDraw);
					return;
				} else {
					// Player has no counter card -> receives the stack and loses turn (no spam!)
					int drawCount = this.pendingDraw;
					giveCards(targetPlayer, world, drawCount);
					this.pendingDraw = 0;
					targetPlayer.sendMessage(
							Text.literal("Bạn không có lá chặn! Đã rút +" + drawCount + " lá.").formatted(Formatting.RED, Formatting.BOLD),
							true
					);
					this.lastActionText = "Bạn rút +" + drawCount + " lá";
					this.botAnimState = 0;
					this.playerTurn = true;
					sync();
					return;
				}
			}
		}

		if (botContinueAfter) {
			if (targetPlayer != null) {
				targetPlayer.sendMessage(Text.literal("Bot đánh " + UnoCardItem.formatShort(played) + " — Bạn bị mất lượt!").formatted(Formatting.GOLD), true);
			}
			this.botContinueAfter = false;
			startBotThinking(28);
			return;
		}

		this.botAnimState = 0;
		this.playerTurn = true;
		if (targetPlayer != null) {
			targetPlayer.sendMessage(
					Text.literal("Bot đánh ").formatted(Formatting.AQUA)
							.append(played.getName())
							.append(Text.literal(" • Tới lượt bạn!").formatted(Formatting.GREEN)),
					true
			);
		}
		sync();
	}

	public void handlePromptResponse(World world, BlockPos pos, ServerPlayerEntity player, String mode, boolean accept) {
		if ("drawn_playable".equals(mode)) {
			if (!accept) {
				this.lastDrawnCard = ItemStack.EMPTY;
				player.sendMessage(Text.literal("Đã giữ lá bài trên tay.").formatted(Formatting.GRAY), true);
				if (isBotActive()) {
					startBotThinking(32);
				}
				return;
			}
			// Find the drawn card in player's inventory
			ItemStack wanted = this.lastDrawnCard;
			this.lastDrawnCard = ItemStack.EMPTY;
			int slot = UnoTableBlock.findExactCardSlot(player, wanted);
			if (slot == -1) {
				return;
			}
			ItemStack stack = player.getInventory().getStack(slot);
			String col = UnoCardItem.getCardColor(stack);
			String val = UnoCardItem.getValue(stack);
			if ("wild".equals(col)) {
				// Open color picker GUI seamlessly!
				PacketByteBuf buf = PacketByteBufs.create();
				buf.writeBlockPos(pos);
				buf.writeBoolean(true);
				buf.writeString(val);
				ServerPlayNetworking.send(player, UnoTableMod.OPEN_COLOR_PICKER_PACKET, buf);
				return;
			}
			ItemStack played = stack.copy();
			played.setCount(1);
			if (!player.getAbilities().creativeMode) {
				stack.decrement(1);
			}
			UnoTableBlock.applyPlayerPlay(world, pos, this, player, played, col, val);
			return;
		}

		if ("counter_draw2".equals(mode) || "counter_draw4".equals(mode)) {
			String requiredTopVal = "counter_draw4".equals(mode) ? "draw4" : "draw2";
			if (!accept) {
				int drawCount = Math.max(2, this.pendingDraw);
				giveCards(player, world, drawCount);
				this.pendingDraw = 0;
				this.playerTurn = true;
				this.lastActionText = "Bạn nhận phạt +" + drawCount + " lá!";
				player.sendMessage(Text.literal("Đã nhận phạt +" + drawCount + " lá!").formatted(Formatting.RED), true);
				sync();
				return;
			}
			int slot = UnoTableBlock.findCounterSlot(player, requiredTopVal);
			if (slot == -1) {
				int drawCount = Math.max(2, this.pendingDraw);
				giveCards(player, world, drawCount);
				this.pendingDraw = 0;
				this.playerTurn = true;
				sync();
				return;
			}
			ItemStack stack = player.getInventory().getStack(slot);
			String col = UnoCardItem.getCardColor(stack);
			String val = UnoCardItem.getValue(stack);
			if ("wild".equals(col)) {
				// Wild +4 counter -> open Color Picker so player gets to pick color too!
				PacketByteBuf buf = PacketByteBufs.create();
				buf.writeBlockPos(pos);
				buf.writeBoolean(true);
				buf.writeString(val);
				ServerPlayNetworking.send(player, UnoTableMod.OPEN_COLOR_PICKER_PACKET, buf);
				return;
			}
			ItemStack played = stack.copy();
			played.setCount(1);
			if (!player.getAbilities().creativeMode) {
				stack.decrement(1);
			}
			UnoTableBlock.applyPlayerPlay(world, pos, this, player, played, col, val);
		}
	}

	public static void sendPrompt(ServerPlayerEntity player, BlockPos pos, String mode, ItemStack cardStack, int pendingDraw) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeBlockPos(pos);
		buf.writeString(mode);
		buf.writeItemStack(cardStack);
		buf.writeInt(pendingDraw);
		ServerPlayNetworking.send(player, UnoTableMod.OPEN_PROMPT_PACKET, buf);
	}

	@Nullable
	private ServerPlayerEntity getSoloPlayer(World world) {
		if (soloPlayerUuid != null && world.getServer() != null) {
			return world.getServer().getPlayerManager().getPlayer(soloPlayerUuid);
		}
		return null;
	}

	private int pickBotCardIndex(List<Integer> legalIndices, int playerCards, World world) {
		if (botDifficulty == 1) {
			return legalIndices.get(world.random.nextInt(legalIndices.size()));
		}
		String dominant = pickBestColorForBot(world);
		int bestIdx = legalIndices.get(0);
		int bestScore = Integer.MIN_VALUE;
		for (int idx : legalIndices) {
			ItemStack c = botHand.get(idx);
			String col = UnoCardItem.getCardColor(c);
			String val = UnoCardItem.getValue(c);
			int score = 0;
			if (botDifficulty == 2) {
				if (!"wild".equals(col)) score += 20;
				if (col.equals(dominant)) score += 10;
				if ("draw2".equals(val) || "skip".equals(val) || "reverse".equals(val)) score += 5;
			} else {
				if (playerCards <= 2) {
					if ("draw4".equals(val)) score += 65;
					else if ("draw2".equals(val)) score += 55;
					else if ("skip".equals(val) || "reverse".equals(val)) score += 45;
				} else {
					if (!"wild".equals(col)) score += 30;
					if (col.equals(dominant)) score += 20;
					if ("draw2".equals(val) || "skip".equals(val) || "reverse".equals(val)) score += 12;
				}
			}
			if (score > bestScore) {
				bestScore = score;
				bestIdx = idx;
			}
		}
		return bestIdx;
	}

	private String pickBestColorForBot(World world) {
		String[] colors = {"red", "yellow", "green", "blue"};
		if (botDifficulty == 1) return colors[world.random.nextInt(4)];
		int r = 0, y = 0, g = 0, b = 0;
		for (ItemStack c : botHand) {
			switch (UnoCardItem.getCardColor(c)) {
				case "red" -> r++;
				case "yellow" -> y++;
				case "green" -> g++;
				case "blue" -> b++;
			}
		}
		String best = "red";
		int max = r;
		if (y > max) { max = y; best = "yellow"; }
		if (g > max) { max = g; best = "green"; }
		if (b > max) { best = "blue"; }
		return best;
	}

	private static void giveCards(ServerPlayerEntity player, World world, int count) {
		for (int i = 0; i < count; i++) {
			ItemStack drawn = UnoTableMod.createRandomCard(world.random, false);
			if (!player.getInventory().insertStack(drawn)) {
				player.dropItem(drawn, false);
			}
		}
	}

	@Override
	protected void writeNbt(NbtCompound nbt) {
		super.writeNbt(nbt);
		if (!topCard.isEmpty()) nbt.put("TopCard", topCard.writeNbt(new NbtCompound()));
		nbt.putString("ActiveColor", activeColor);
		nbt.putFloat("CardYaw", cardYaw);
		nbt.putInt("PendingDraw", pendingDraw);
		nbt.putBoolean("PlayerTurn", playerTurn);
		nbt.putString("LastAction", lastActionText);
		nbt.putInt("BotDifficulty", botDifficulty);
		nbt.putInt("BotAnimState", botAnimState);
		nbt.putInt("BotAnimTicks", botAnimTicks);
		nbt.putInt("BotAnimMaxTicks", botAnimMaxTicks);
		if (!botPendingCard.isEmpty()) nbt.put("BotPendingCard", botPendingCard.writeNbt(new NbtCompound()));
		if (soloPlayerUuid != null) nbt.putUuid("SoloPlayerUuid", soloPlayerUuid);
		NbtList list = new NbtList();
		for (ItemStack s : botHand) list.add(s.writeNbt(new NbtCompound()));
		nbt.put("BotHand", list);
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		super.readNbt(nbt);
		this.topCard = nbt.contains("TopCard") ? ItemStack.fromNbt(nbt.getCompound("TopCard")) : ItemStack.EMPTY;
		this.activeColor = nbt.getString("ActiveColor");
		this.cardYaw = nbt.getFloat("CardYaw");
		this.pendingDraw = nbt.getInt("PendingDraw");
		this.playerTurn = !nbt.contains("PlayerTurn") || nbt.getBoolean("PlayerTurn");
		this.lastActionText = nbt.getString("LastAction");
		this.botDifficulty = nbt.getInt("BotDifficulty");
		this.botAnimState = nbt.getInt("BotAnimState");
		this.botAnimTicks = nbt.getInt("BotAnimTicks");
		this.botAnimMaxTicks = Math.max(1, nbt.getInt("BotAnimMaxTicks"));
		this.botPendingCard = nbt.contains("BotPendingCard") ? ItemStack.fromNbt(nbt.getCompound("BotPendingCard")) : ItemStack.EMPTY;
		this.soloPlayerUuid = nbt.containsUuid("SoloPlayerUuid") ? nbt.getUuid("SoloPlayerUuid") : null;
		this.botHand.clear();
		if (nbt.contains("BotHand", NbtElement.LIST_TYPE)) {
			NbtList list = nbt.getList("BotHand", NbtElement.COMPOUND_TYPE);
			for (int i = 0; i < list.size(); i++) {
				this.botHand.add(ItemStack.fromNbt(list.getCompound(i)));
			}
		}
	}

	@Nullable
	@Override
	public Packet<ClientPlayPacketListener> toUpdatePacket() {
		return BlockEntityUpdateS2CPacket.create(this);
	}

	@Override
	public NbtCompound toInitialChunkDataNbt() {
		return createNbt();
	}
}
