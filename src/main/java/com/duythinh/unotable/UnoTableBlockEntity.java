package com.duythinh.unotable;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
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

	// Solo AI Bot state
	private int botDifficulty = 0; // 0=Off, 1=Easy, 2=Normal, 3=Hard
	private final List<ItemStack> botHand = new ArrayList<>();
	private int botDelayTicks = 0;
	@Nullable
	private UUID soloPlayerUuid = null;

	public UnoTableBlockEntity(BlockPos pos, BlockState state) {
		super(UnoTableMod.UNO_TABLE_BLOCK_ENTITY, pos, state);
	}

	public ItemStack getTopCard() {
		return topCard;
	}

	public String getActiveColor() {
		return activeColor;
	}

	public float getCardYaw() {
		return cardYaw;
	}

	public boolean hasCard() {
		return !topCard.isEmpty();
	}

	public int getBotDifficulty() {
		return botDifficulty;
	}

	public int getBotCardCount() {
		return botHand.size();
	}

	public boolean isBotActive() {
		return botDifficulty > 0;
	}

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

	public void startBotMatch(PlayerEntity player, int difficulty) {
		this.botDifficulty = difficulty;
		this.soloPlayerUuid = player.getUuid();
		this.botDelayTicks = 0;
		this.botHand.clear();
		if (world != null) {
			for (int i = 0; i < 7; i++) {
				this.botHand.add(UnoTableMod.createRandomCard(world.random, false));
			}
		}
		sync();
	}

	public void botDrawCards(int count) {
		if (world == null) return;
		for (int i = 0; i < count; i++) {
			botHand.add(UnoTableMod.createRandomCard(world.random, false));
		}
		sync();
	}

	public void scheduleBotTurn(int ticks) {
		if (isBotActive() && botDelayTicks <= 0) {
			this.botDelayTicks = ticks;
			markDirty();
		}
	}

	public void clearAll() {
		this.topCard = ItemStack.EMPTY;
		this.activeColor = "";
		this.cardYaw = 0.0f;
		this.botDifficulty = 0;
		this.botDelayTicks = 0;
		this.botHand.clear();
		this.soloPlayerUuid = null;
		sync();
	}

	public static void tick(World world, BlockPos pos, BlockState state, UnoTableBlockEntity table) {
		if (world.isClient || !table.isBotActive() || table.botDelayTicks <= 0) {
			return;
		}
		table.botDelayTicks--;
		if (table.botDelayTicks == 0) {
			table.executeBotTurn(world, pos);
		}
	}

	private void executeBotTurn(World world, BlockPos pos) {
		if (botHand.isEmpty()) {
			return;
		}
		ServerPlayerEntity targetPlayer = (soloPlayerUuid != null && world.getServer() != null)
				? world.getServer().getPlayerManager().getPlayer(soloPlayerUuid)
				: null;
		int playerCards = targetPlayer != null ? UnoTableBlock.countPlayerUnoCards(targetPlayer) : 5;

		String topValue = hasCard() ? UnoCardItem.getValue(topCard) : "";
		List<Integer> legalIndices = new ArrayList<>();
		for (int i = 0; i < botHand.size(); i++) {
			ItemStack c = botHand.get(i);
			String cColor = UnoCardItem.getCardColor(c);
			String cVal = UnoCardItem.getValue(c);
			if (!hasCard() || "wild".equals(cColor) || cColor.equals(activeColor) || cVal.equals(topValue)) {
				legalIndices.add(i);
			}
		}

		if (legalIndices.isEmpty()) {
			botDrawCards(1);
			world.playSound(null, pos, SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.BLOCKS, 0.9f, 0.95f);
			UnoTableBlock.broadcastNearby(world, pos,
					Text.literal("[UNO Bot - " + getDifficultyName(botDifficulty) + "] ").formatted(Formatting.AQUA)
							.append(Text.literal("Không có bài phù hợp, Bot rút 1 lá! (Còn " + botHand.size() + " lá)").formatted(Formatting.GRAY))
			);
			return;
		}

		int chosenIdx = pickBotCardIndex(legalIndices, playerCards, world);
		ItemStack rawCard = botHand.remove(chosenIdx);
		String cColor = UnoCardItem.getCardColor(rawCard);
		String cVal = UnoCardItem.getValue(rawCard);
		boolean isWild = "wild".equals(cColor);

		String newColor = isWild ? pickBestColorForBot(world) : cColor;
		ItemStack played = isWild ? UnoCardItem.createCard("wild", cVal, newColor) : rawCard;
		float yaw = (world.random.nextFloat() - 0.5f) * 42.0f;
		setTopCard(played, newColor, yaw);
		world.playSound(null, pos, SoundEvents.ENTITY_ITEM_FRAME_PLACE, SoundCategory.BLOCKS, 1.0f, 0.95f + world.random.nextFloat() * 0.2f);

		StringBuilder extra = new StringBuilder();
		if ("draw2".equals(cVal) && targetPlayer != null) {
			giveCards(targetPlayer, world, 2);
			extra.append(" — Bạn bị rút +2 lá!");
			world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.BLOCKS, 1.0f, 1.4f);
		} else if ("draw4".equals(cVal) && targetPlayer != null) {
			giveCards(targetPlayer, world, 4);
			extra.append(" — Bạn bị rút +4 lá!");
			world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.BLOCKS, 1.0f, 1.6f);
		} else if ("skip".equals(cVal) || "reverse".equals(cVal)) {
			extra.append(" — Bạn mất lượt! Bot đánh tiếp...");
			scheduleBotTurn(28);
		}

		UnoTableBlock.broadcastNearby(world, pos,
				Text.literal("[UNO Bot - " + getDifficultyName(botDifficulty) + "] ").formatted(Formatting.AQUA, Formatting.BOLD)
						.append(Text.literal("đánh ").formatted(Formatting.WHITE))
						.append(played.getName())
						.append(Text.literal(" (Còn " + botHand.size() + " lá)" + extra).formatted(Formatting.GOLD))
		);

		if (botHand.size() == 1) {
			UnoTableBlock.broadcastNearby(world, pos,
					Text.literal("⚠ [UNO Bot] UNO! Bot chỉ còn đúng 1 lá!").formatted(Formatting.RED, Formatting.BOLD));
		} else if (botHand.isEmpty()) {
			world.playSound(null, pos, SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.BLOCKS, 1.0f, 0.8f);
			UnoTableBlock.broadcastNearby(world, pos,
					Text.literal("★ [UNO] BOT (" + getDifficultyName(botDifficulty) + ") ĐÃ THẮNG! Shift + Chuột phải bàn để chơi ván mới.").formatted(Formatting.RED, Formatting.BOLD));
			this.botDelayTicks = 0;
			sync();
		}
	}

	private int pickBotCardIndex(List<Integer> legalIndices, int playerCards, World world) {
		if (botDifficulty == 1) {
			// Easy: completely random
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
				// Normal: prefer colored cards over wilds, slight bonus for matching dominant color
				if (!"wild".equals(col)) score += 20;
				if (col.equals(dominant)) score += 10;
				if ("draw2".equals(val) || "skip".equals(val) || "reverse".equals(val)) score += 5;
			} else {
				// Hard: aggressive when player is low on cards, strategic color control
				if (playerCards <= 2) {
					if ("draw4".equals(val)) score += 60;
					else if ("draw2".equals(val)) score += 50;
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
		if (botDifficulty == 1) {
			return colors[world.random.nextInt(colors.length)];
		}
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

	private static void giveCards(PlayerEntity player, World world, int count) {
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
		if (!topCard.isEmpty()) {
			nbt.put("TopCard", topCard.writeNbt(new NbtCompound()));
		}
		nbt.putString("ActiveColor", activeColor);
		nbt.putFloat("CardYaw", cardYaw);
		nbt.putInt("BotDifficulty", botDifficulty);
		nbt.putInt("BotDelayTicks", botDelayTicks);
		if (soloPlayerUuid != null) {
			nbt.putUuid("SoloPlayerUuid", soloPlayerUuid);
		}
		NbtList list = new NbtList();
		for (ItemStack s : botHand) {
			list.add(s.writeNbt(new NbtCompound()));
		}
		nbt.put("BotHand", list);
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		super.readNbt(nbt);
		if (nbt.contains("TopCard")) {
			this.topCard = ItemStack.fromNbt(nbt.getCompound("TopCard"));
		} else {
			this.topCard = ItemStack.EMPTY;
		}
		this.activeColor = nbt.getString("ActiveColor");
		this.cardYaw = nbt.getFloat("CardYaw");
		this.botDifficulty = nbt.getInt("BotDifficulty");
		this.botDelayTicks = nbt.getInt("BotDelayTicks");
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
