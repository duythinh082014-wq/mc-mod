package com.duythinh.unotable;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.RotationAxis;

public class UnoTableBlockEntityRenderer implements BlockEntityRenderer<UnoTableBlockEntity> {
	private final ItemRenderer itemRenderer;
	private final TextRenderer textRenderer;
	private final ItemStack cardBackStack = new ItemStack(UnoTableMod.UNO_BACK);

	public UnoTableBlockEntityRenderer(BlockEntityRendererFactory.Context ctx) {
		this.itemRenderer = ctx.getItemRenderer();
		this.textRenderer = ctx.getTextRenderer();
	}

	@Override
	public void render(UnoTableBlockEntity entity, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, int overlay) {
		// 1. Render face-down draw pile on the left side of the big table
		for (int i = 0; i < 4; i++) {
			matrices.push();
			matrices.translate(-0.18, 1.012 + i * 0.012, 0.38);
			matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(14.0f + i * 2.0f));
			matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
			matrices.scale(0.88f, 0.88f, 0.88f);
			itemRenderer.renderItem(cardBackStack, ModelTransformationMode.FIXED, light, overlay, matrices, vertexConsumers, entity.getWorld(), 0);
			matrices.pop();
		}

		// 2. Render Bot's face-down fanned cards on the far edge when Bot is active
		if (entity.isBotActive()) {
			int showCount = Math.min(entity.getBotCardCount(), 7);
			for (int i = 0; i < showCount; i++) {
				double spread = (i - (showCount - 1) / 2.0) * 0.22;
				matrices.push();
				matrices.translate(0.5 + spread, 1.02 + i * 0.004, -0.34);
				matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) (spread * -35.0)));
				matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
				matrices.scale(0.72f, 0.72f, 0.72f);
				itemRenderer.renderItem(cardBackStack, ModelTransformationMode.FIXED, light, overlay, matrices, vertexConsumers, entity.getWorld(), 0);
				matrices.pop();
			}
		}

		// 3. Render top played card BIG & FLAT in the center
		if (entity.hasCard()) {
			ItemStack card = entity.getTopCard();
			matrices.push();
			matrices.translate(0.56, 1.022, 0.52);
			matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(entity.getCardYaw()));
			matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
			matrices.scale(1.12f, 1.12f, 1.12f);
			itemRenderer.renderItem(card, ModelTransformationMode.FIXED, light, overlay, matrices, vertexConsumers, entity.getWorld(), 0);
			matrices.pop();

			// Floating active card label
			drawLabel(matrices, vertexConsumers, light, card.getName(), 0.5, 1.56);
		}

		// 4. Floating Bot status label
		if (entity.isBotActive()) {
			Text botText = Text.literal("Bot (" + UnoTableBlockEntity.getDifficultyName(entity.getBotDifficulty()) + "): " + entity.getBotCardCount() + " lá")
					.formatted(Formatting.AQUA, Formatting.BOLD);
			drawLabel(matrices, vertexConsumers, light, botText, 0.5, entity.hasCard() ? 1.80 : 1.56);
		}
	}

	private void drawLabel(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, Text text, double x, double y) {
		matrices.push();
		matrices.translate(x, y, 0.5);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0f));
		matrices.scale(-0.022f, -0.022f, 0.022f);
		float xOffset = -textRenderer.getWidth(text) / 2.0f;
		textRenderer.draw(text, xOffset, 0.0f, 0xFFFFFF, true, matrices.peek().getPositionMatrix(), vertexConsumers, TextRenderer.TextLayerType.NORMAL, 0x70000000, light);
		matrices.pop();
	}
}
