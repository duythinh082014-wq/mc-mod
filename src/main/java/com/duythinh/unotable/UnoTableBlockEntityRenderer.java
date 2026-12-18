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
import net.minecraft.util.math.RotationAxis;

public class UnoTableBlockEntityRenderer implements BlockEntityRenderer<UnoTableBlockEntity> {
	private final ItemRenderer itemRenderer;
	private final TextRenderer textRenderer;

	public UnoTableBlockEntityRenderer(BlockEntityRendererFactory.Context ctx) {
		this.itemRenderer = ctx.getItemRenderer();
		this.textRenderer = ctx.getTextRenderer();
	}

	@Override
	public void render(UnoTableBlockEntity entity, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, int overlay) {
		if (!entity.hasCard()) {
			return;
		}

		ItemStack card = entity.getTopCard();

		// Render card lying flat on the tabletop
		matrices.push();
		matrices.translate(0.5, 1.015, 0.5);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(entity.getCardYaw()));
		matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
		matrices.scale(0.68f, 0.68f, 0.68f);
		itemRenderer.renderItem(card, ModelTransformationMode.FIXED, light, overlay, matrices, vertexConsumers, entity.getWorld(), 0);
		matrices.pop();

		// Render floating card label above the table
		Text label = card.getName();
		matrices.push();
		matrices.translate(0.5, 1.38, 0.5);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0f));
		matrices.scale(-0.02f, -0.02f, 0.02f);
		float xOffset = -textRenderer.getWidth(label) / 2.0f;
		textRenderer.draw(label, xOffset, 0.0f, 0xFFFFFF, true, matrices.peek().getPositionMatrix(), vertexConsumers, TextRenderer.TextLayerType.NORMAL, 0x60000000, light);
		matrices.pop();
	}
}
