package com.duythinh.unotable;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

public class UnoColorScreen extends Screen {
	private final BlockPos tablePos;
	private final boolean isMainHand;
	private final String cardValue;

	public UnoColorScreen(BlockPos tablePos, boolean isMainHand, String cardValue) {
		super(Text.literal("Chọn màu UNO"));
		this.tablePos = tablePos;
		this.isMainHand = isMainHand;
		this.cardValue = cardValue;
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int cy = this.height / 2;
		int bw = 110;
		int bh = 28;
		int gap = 12;

		addDrawableChild(ButtonWidget.builder(Text.literal("ĐỎ").formatted(Formatting.RED, Formatting.BOLD), btn -> sendChoice("red"))
				.dimensions(cx - bw - gap / 2, cy - bh, bw, bh).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("VÀNG").formatted(Formatting.YELLOW, Formatting.BOLD), btn -> sendChoice("yellow"))
				.dimensions(cx + gap / 2, cy - bh, bw, bh).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("XANH LÁ").formatted(Formatting.GREEN, Formatting.BOLD), btn -> sendChoice("green"))
				.dimensions(cx - bw - gap / 2, cy + gap, bw, bh).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("XANH DƯƠNG").formatted(Formatting.AQUA, Formatting.BOLD), btn -> sendChoice("blue"))
				.dimensions(cx + gap / 2, cy + gap, bw, bh).build());
	}

	private void sendChoice(String color) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeBlockPos(tablePos);
		buf.writeBoolean(isMainHand);
		buf.writeString(color);
		ClientPlayNetworking.send(UnoTableMod.PLAY_WILD_PACKET, buf);
		this.close();
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		this.renderBackground(context);
		int cx = this.width / 2;
		int cy = this.height / 2;
		context.fill(cx - 135, cy - 68, cx + 135, cy + 56, 0xCC181820);
		String heading = "draw4".equals(cardValue) ? "Lá Đổi Màu +4 — Chọn màu tiếp theo!" : "Lá Đổi Màu — Chọn màu tiếp theo!";
		context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(heading).formatted(Formatting.GOLD, Formatting.BOLD), cx, cy - 52, 0xFFFFFF);
		super.render(context, mouseX, mouseY, delta);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
