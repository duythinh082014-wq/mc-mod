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

public class UnoBotScreen extends Screen {
	private final BlockPos tablePos;
	private final int currentDiff;

	public UnoBotScreen(BlockPos tablePos, int currentDiff) {
		super(Text.literal("Solo với Bot AI"));
		this.tablePos = tablePos;
		this.currentDiff = currentDiff;
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int cy = this.height / 2;
		int bw = 200;
		int bh = 24;

		addDrawableChild(ButtonWidget.builder(Text.literal("Chơi Solo Bot: DỄ").formatted(Formatting.GREEN, Formatting.BOLD), btn -> sendAction(1))
				.dimensions(cx - bw / 2, cy - 38, bw, bh).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("Chơi Solo Bot: THƯỜNG").formatted(Formatting.YELLOW, Formatting.BOLD), btn -> sendAction(2))
				.dimensions(cx - bw / 2, cy - 8, bw, bh).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("Chơi Solo Bot: KHÓ").formatted(Formatting.RED, Formatting.BOLD), btn -> sendAction(3))
				.dimensions(cx - bw / 2, cy + 22, bw, bh).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("Dọn bàn & Tắt Bot").formatted(Formatting.GRAY), btn -> sendAction(0))
				.dimensions(cx - bw / 2, cy + 56, bw, bh).build());
	}

	private void sendAction(int diff) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeBlockPos(tablePos);
		buf.writeInt(diff);
		ClientPlayNetworking.send(UnoTableMod.BOT_CONTROL_PACKET, buf);
		this.close();
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		this.renderBackground(context);
		int cx = this.width / 2;
		int cy = this.height / 2;
		context.fill(cx - 125, cy - 82, cx + 125, cy + 94, 0xCC181820);
		context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("CHỌN ĐỘ KHÓ BOT UNO").formatted(Formatting.GOLD, Formatting.BOLD), cx, cy - 68, 0xFFFFFF);
		Text status = Text.literal("Hiện tại: " + UnoTableBlockEntity.getDifficultyName(currentDiff)).formatted(Formatting.AQUA);
		context.drawCenteredTextWithShadow(this.textRenderer, status, cx, cy - 54, 0xFFFFFF);
		super.render(context, mouseX, mouseY, delta);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
