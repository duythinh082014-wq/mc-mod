package com.duythinh.unotable;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

public class UnoPromptScreen extends Screen {
	private final BlockPos tablePos;
	private final String mode;
	private final ItemStack previewCard;
	private final int pendingDraw;

	public UnoPromptScreen(BlockPos tablePos, String mode, ItemStack previewCard, int pendingDraw) {
		super(Text.literal("UNO Lựa chọn"));
		this.tablePos = tablePos;
		this.mode = mode;
		this.previewCard = previewCard;
		this.pendingDraw = pendingDraw;
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int cy = this.height / 2;
		boolean isCounter = mode.startsWith("counter_");
		String yesLabel = isCounter ? "ĐÁNH CHẶN" : "ĐÁNH NGAY";
		String noLabel = isCounter ? "NHẬN PHẠT (+" + pendingDraw + ")" : "GIỮ LẠI";

		addDrawableChild(ButtonWidget.builder(Text.literal(yesLabel).formatted(Formatting.GREEN, Formatting.BOLD), btn -> send(true))
				.dimensions(cx - 118, cy + 42, 112, 26).build());
		addDrawableChild(ButtonWidget.builder(Text.literal(noLabel).formatted(isCounter ? Formatting.RED : Formatting.GRAY, Formatting.BOLD), btn -> send(false))
				.dimensions(cx + 6, cy + 42, 112, 26).build());
	}

	private void send(boolean accept) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeBlockPos(tablePos);
		buf.writeString(mode);
		buf.writeBoolean(accept);
		ClientPlayNetworking.send(UnoTableMod.PROMPT_RESPONSE_PACKET, buf);
		this.close();
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		this.renderBackground(context);
		int cx = this.width / 2;
		int cy = this.height / 2;

		context.fill(cx - 138, cy - 86, cx + 138, cy + 80, 0xD8181822);

		boolean isCounter = mode.startsWith("counter_");
		String title = isCounter
				? "BỊ CỘNG DỒN +" + pendingDraw + "! ĐÁNH HAY NHẬN PHẠT?"
				: "BẠN VỪA RÚT ĐƯỢC LÁ ĐÁNH ĐƯỢC!";
		context.drawCenteredTextWithShadow(this.textRenderer,
				Text.literal(title).formatted(isCounter ? Formatting.RED : Formatting.GOLD, Formatting.BOLD),
				cx, cy - 72, 0xFFFFFF);

		// Draw actual crisp UNO card texture scaled 3x right in front of the player!
		context.getMatrices().push();
		context.getMatrices().translate(cx - 24, cy - 50, 0);
		context.getMatrices().scale(3.0f, 3.0f, 1.0f);
		context.drawItem(previewCard, 0, 0);
		context.getMatrices().pop();

		context.drawCenteredTextWithShadow(this.textRenderer, previewCard.getName(), cx, cy + 16, 0xFFFFFF);
		super.render(context, mouseX, mouseY, delta);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
