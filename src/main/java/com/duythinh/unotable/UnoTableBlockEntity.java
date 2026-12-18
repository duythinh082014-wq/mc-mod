package com.duythinh.unotable;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

public class UnoTableBlockEntity extends BlockEntity {
	private ItemStack topCard = ItemStack.EMPTY;
	private String activeColor = "";
	private float cardYaw = 0.0f;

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

	public void setTopCard(ItemStack stack, String activeColor, float yaw) {
		this.topCard = stack.copy();
		this.topCard.setCount(1);
		this.activeColor = activeColor;
		this.cardYaw = yaw;
		markDirty();
		if (world != null && !world.isClient) {
			world.updateListeners(pos, getCachedState(), getCachedState(), 3);
		}
	}

	public void clearTable() {
		this.topCard = ItemStack.EMPTY;
		this.activeColor = "";
		this.cardYaw = 0.0f;
		markDirty();
		if (world != null && !world.isClient) {
			world.updateListeners(pos, getCachedState(), getCachedState(), 3);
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
