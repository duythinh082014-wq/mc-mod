package com.duythinh.unotable;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

public class UnoTableBlockEntityRenderer implements BlockEntityRenderer<UnoTableBlockEntity> {
	private static final Identifier BOT_SKIN = new Identifier("textures/entity/player/wide/steve.png");

	private final ItemRenderer itemRenderer;
	private final TextRenderer textRenderer;
	private final PlayerEntityModel<?> botModel;
	private final ItemStack cardBackStack = new ItemStack(UnoTableMod.UNO_BACK);

	public UnoTableBlockEntityRenderer(BlockEntityRendererFactory.Context ctx) {
		this.itemRenderer = ctx.getItemRenderer();
		this.textRenderer = ctx.getTextRenderer();
		ModelPart part = ctx.getLayerModelPart(EntityModelLayers.PLAYER);
		this.botModel = new PlayerEntityModel<>(part, false);
		this.botModel.setVisible(true);
	}

	@Override
	public void render(UnoTableBlockEntity entity, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, int overlay) {
		// 1. Face-down draw pile on the left side of the big table
		for (int i = 0; i < 4; i++) {
			matrices.push();
			matrices.translate(-0.22, 1.012 + i * 0.012, 0.36);
			matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(14.0f + i * 2.0f));
			matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
			matrices.scale(0.88f, 0.88f, 0.88f);
			itemRenderer.renderItem(cardBackStack, ModelTransformationMode.FIXED, light, overlay, matrices, vertexConsumers, entity.getWorld(), 0);
			matrices.pop();
		}

		// 2. Top played card BIG & FLAT in the center
		if (entity.hasCard()) {
			ItemStack card = entity.getTopCard();
			matrices.push();
			matrices.translate(0.56, 1.022, 0.52);
			matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(entity.getCardYaw()));
			matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
			matrices.scale(1.12f, 1.12f, 1.12f);
			itemRenderer.renderItem(card, ModelTransformationMode.FIXED, light, overlay, matrices, vertexConsumers, entity.getWorld(), 0);
			matrices.pop();
		}

		// 3. 3D AI Bot Avatar sitting opposite the table + smooth card-holding & playing animation!
		if (entity.isBotActive()) {
			renderBotHand(entity, matrices, vertexConsumers, light, overlay);
			renderBotAvatar(entity, tickDelta, matrices, vertexConsumers, light);
		}

		// 4. Clean camera-facing floating status above the table (replaces messy chat spam!)
		renderFloatingStatus(entity, matrices, vertexConsumers, light);
	}

	private void renderBotHand(UnoTableBlockEntity entity, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, int overlay) {
		int showCount = Math.min(entity.getBotCardCount(), 7);
		for (int i = 0; i < showCount; i++) {
			double spread = (i - (showCount - 1) / 2.0) * 0.20;
			matrices.push();
			matrices.translate(0.5 + spread, 1.02 + i * 0.004, -0.32);
			matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) (spread * -32.0)));
			matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
			matrices.scale(0.68f, 0.68f, 0.68f);
			itemRenderer.renderItem(cardBackStack, ModelTransformationMode.FIXED, light, overlay, matrices, vertexConsumers, entity.getWorld(), 0);
			matrices.pop();
		}
	}

	private void renderBotAvatar(UnoTableBlockEntity entity, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
		long time = entity.getWorld() != null ? entity.getWorld().getTime() : 0L;
		float breathe = MathHelper.sin((time + tickDelta) * 0.09f) * 0.04f;

		int animState = entity.getBotAnimState();
		float progress = 0.0f;
		if (animState > 0 && entity.getBotAnimMaxTicks() > 0) {
			progress = MathHelper.clamp(1.0f - (entity.getBotAnimTicks() - tickDelta) / (float) entity.getBotAnimMaxTicks(), 0.0f, 1.0f);
		}

		// Animate right arm & head based on state
		botModel.head.pitch = 0.35f; // looks down at the table
		botModel.head.yaw = animState == 1 ? MathHelper.sin((time + tickDelta) * 0.16f) * 0.18f : 0.0f;
		botModel.hat.copyTransform(botModel.head);

		botModel.leftArm.pitch = -0.35f + breathe;
		botModel.leftArm.roll = -0.10f;
		botModel.rightArm.pitch = -0.35f - breathe;
		botModel.rightArm.roll = 0.10f;
		botModel.rightLeg.pitch = -1.45f; // seated pose
		botModel.leftLeg.pitch = -1.45f;
		botModel.body.pitch = 0.05f + breathe * 0.3f;

		if (animState == 2) {
			// Lift card up clearly, pause, then swing forward onto the table!
			float swing = progress < 0.45f
					? MathHelper.lerp(progress / 0.45f, -0.35f, -1.65f)
					: MathHelper.lerp((progress - 0.45f) / 0.55f, -1.65f, -0.85f);
			botModel.rightArm.pitch = swing;
		} else if (animState == 3) {
			// Reach toward draw pile and pull back
			float reach = MathHelper.sin(progress * (float) Math.PI);
			botModel.leftArm.pitch = -0.35f - reach * 0.9f;
		}

		matrices.push();
		matrices.translate(0.5, 1.72, -1.18);
		matrices.scale(-0.92f, -0.92f, 0.92f);
		VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(BOT_SKIN));
		botModel.render(matrices, vc, light, OverlayTexture.DEFAULT_UV, 1.0f, 1.0f, 1.0f, 1.0f);
		matrices.pop();

		// Render the ACTUAL card flying/held in Bot's hand during play animation!
		if (animState == 2 && !entity.getBotPendingCard().isEmpty()) {
			float arcY = MathHelper.sin(progress * (float) Math.PI) * 0.55f;
			double cardZ = MathHelper.lerp(progress, -0.78, 0.52);
			double cardY = 1.25 + arcY - progress * 0.20;
			matrices.push();
			matrices.translate(0.52, cardY, cardZ);
			matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(progress * 25.0f));
			matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(MathHelper.lerp(progress, 20.0f, 90.0f)));
			matrices.scale(0.85f, 0.85f, 0.85f);
			itemRenderer.renderItem(entity.getBotPendingCard(), ModelTransformationMode.FIXED, light, OverlayTexture.DEFAULT_UV, matrices, vertexConsumers, entity.getWorld(), 0);
			matrices.pop();
		} else if (animState == 3) {
			float arcY = MathHelper.sin(progress * (float) Math.PI) * 0.35f;
			double cardX = MathHelper.lerp(progress, -0.22, 0.42);
			double cardZ = MathHelper.lerp(progress, 0.36, -0.45);
			matrices.push();
			matrices.translate(cardX, 1.12 + arcY, cardZ);
			matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
			matrices.scale(0.70f, 0.70f, 0.70f);
			itemRenderer.renderItem(cardBackStack, ModelTransformationMode.FIXED, light, OverlayTexture.DEFAULT_UV, matrices, vertexConsumers, entity.getWorld(), 0);
			matrices.pop();
		}
	}

	private void renderFloatingStatus(UnoTableBlockEntity entity, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
		double y = 1.68;
		if (entity.hasCard()) {
			drawBillboardLabel(matrices, vertexConsumers, light, entity.getTopCard().getName(), 0.5, y);
			y += 0.24;
		}
		if (entity.getPendingDraw() > 0) {
			drawBillboardLabel(matrices, vertexConsumers, light,
					Text.literal("⚠ CỘNG DỒN PHẠT: +" + entity.getPendingDraw() + " lá").formatted(Formatting.RED, Formatting.BOLD),
					0.5, y);
			y += 0.24;
		}
		if (entity.isBotActive()) {
			String turnStr = entity.isPlayerTurn() ? "TỚI LƯỢT BẠN" : "BOT ĐANG ĐÁNH...";
			Formatting turnColor = entity.isPlayerTurn() ? Formatting.GREEN : Formatting.YELLOW;
			drawBillboardLabel(matrices, vertexConsumers, light,
					Text.literal("Bot (" + UnoTableBlockEntity.getDifficultyName(entity.getBotDifficulty()) + "): " + entity.getBotCardCount() + " lá • ").formatted(Formatting.AQUA)
							.append(Text.literal(turnStr).formatted(turnColor, Formatting.BOLD)),
					0.5, y);
		}
	}

	private void drawBillboardLabel(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, Text text, double x, double y) {
		matrices.push();
		matrices.translate(x, y, 0.5);
		matrices.multiply(MinecraftClient.getInstance().getEntityRenderDispatcher().getRotation());
		matrices.scale(-0.022f, -0.022f, 0.022f);
		float xOffset = -textRenderer.getWidth(text) / 2.0f;
		textRenderer.draw(text, xOffset, 0.0f, 0xFFFFFF, true, matrices.peek().getPositionMatrix(), vertexConsumers, TextRenderer.TextLayerType.NORMAL, 0x75000000, light);
		matrices.pop();
	}
}
