package com.harvardgates.client.renderer;

import com.harvardgates.HarvardGatesMod;
import com.harvardgates.block.base.GatePart;
import com.harvardgates.block.harvard.HarvardJohnstonGateBlockEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

public class HarvardJohnstonGateRenderer extends AbstractGateBlockEntityRenderer<HarvardJohnstonGateBlockEntity> {
    private static final Identifier TEX_IRON = HarvardGatesMod.id("textures/block/harvard_iron.png");
    private static final Identifier TEX_BRICK = HarvardGatesMod.id("textures/block/harvard_brick.png");
    private static final Identifier TEX_LIMESTONE = HarvardGatesMod.id("textures/block/harvard_limestone.png");
    private static final Identifier TEX_GOLD = HarvardGatesMod.id("textures/block/harvard_gold.png");
    private static final Identifier TEX_LANTERN = HarvardGatesMod.id("textures/block/harvard_lantern.png");

    public HarvardJohnstonGateRenderer(BlockEntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    protected void renderGate(HarvardJohnstonGateBlockEntity entity, GatePart part, float angleDegrees,
                              float tickDelta, MatrixStack matrices, VertexConsumerProvider consumers,
                              int light, int overlay) {
        if (part == GatePart.LEFT) {
            renderBrickPillar(matrices, consumers, -0.58f, light, overlay);
            renderBrickPillar(matrices, consumers, 2.02f, light, overlay);
            renderOverheadArch(matrices, consumers, light, overlay);
        }

        matrices.push();
        if (part == GatePart.LEFT) {
            matrices.translate(0.02, 0.0, 0.5);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-angleDegrees));
            matrices.translate(-0.02, 0.0, -0.5);
            renderGateLeaf(matrices, consumers, true, light, overlay);
        } else {
            matrices.translate(0.98, 0.0, 0.5);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(angleDegrees));
            matrices.translate(-0.98, 0.0, -0.5);
            renderGateLeaf(matrices, consumers, false, light, overlay);
        }
        matrices.pop();
    }

    private void renderBrickPillar(MatrixStack matrices, VertexConsumerProvider consumers,
                                   float startX, int light, int overlay) {
        float w = 0.56f;
        float zMin = 0.22f;
        float zMax = 0.78f;

        VertexConsumer stone = getBuffer(consumers, TEX_LIMESTONE);
        drawBox(matrices, stone, startX - 0.05f, 0.0f, zMin - 0.05f, startX + w + 0.05f, 0.28f, zMax + 0.05f, light, overlay);
        drawBox(matrices, stone, startX - 0.02f, 0.28f, zMin - 0.02f, startX + w + 0.02f, 0.36f, zMax + 0.02f, light, overlay);

        VertexConsumer brick = getBuffer(consumers, TEX_BRICK);
        drawBox(matrices, brick, startX, 0.36f, zMin, startX + w, 2.55f, zMax, light, overlay);

        drawBox(matrices, stone, startX - 0.05f, 2.55f, zMin - 0.05f, startX + w + 0.05f, 2.68f, zMax + 0.05f, light, overlay);
        drawBox(matrices, stone, startX - 0.09f, 2.68f, zMin - 0.09f, startX + w + 0.09f, 2.80f, zMax + 0.09f, light, overlay);
        drawBox(matrices, stone, startX + 0.04f, 2.80f, zMin + 0.04f, startX + w - 0.04f, 2.90f, zMax - 0.04f, light, overlay);

        float cx = startX + w / 2.0f;
        float cz = 0.50f;
        VertexConsumer iron = getBuffer(consumers, TEX_IRON);
        drawBox(matrices, iron, cx - 0.06f, 2.90f, cz - 0.06f, cx + 0.06f, 3.04f, cz + 0.06f, light, overlay);
        drawBox(matrices, iron, cx - 0.14f, 3.04f, cz - 0.14f, cx + 0.14f, 3.10f, cz + 0.14f, light, overlay);

        VertexConsumer lantern = getBuffer(consumers, TEX_LANTERN);
        int fullLight = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        drawBox(matrices, lantern, cx - 0.11f, 3.10f, cz - 0.11f, cx + 0.11f, 3.38f, cz + 0.11f, fullLight, overlay);

        drawBox(matrices, iron, cx - 0.13f, 3.10f, cz - 0.13f, cx - 0.10f, 3.38f, cz - 0.10f, light, overlay);
        drawBox(matrices, iron, cx + 0.10f, 3.10f, cz - 0.13f, cx + 0.13f, 3.38f, cz - 0.10f, light, overlay);
        drawBox(matrices, iron, cx - 0.13f, 3.10f, cz + 0.10f, cx - 0.10f, 3.38f, cz + 0.13f, light, overlay);
        drawBox(matrices, iron, cx + 0.10f, 3.10f, cz + 0.10f, cx + 0.13f, 3.38f, cz + 0.13f, light, overlay);

        drawBox(matrices, iron, cx - 0.16f, 3.38f, cz - 0.16f, cx + 0.16f, 3.44f, cz + 0.16f, light, overlay);
        drawBox(matrices, iron, cx - 0.08f, 3.44f, cz - 0.08f, cx + 0.08f, 3.50f, cz + 0.08f, light, overlay);
        VertexConsumer gold = getBuffer(consumers, TEX_GOLD);
        drawBox(matrices, gold, cx - 0.03f, 3.50f, cz - 0.03f, cx + 0.03f, 3.58f, cz + 0.03f, light, overlay);
    }

    private void renderOverheadArch(MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay) {
        VertexConsumer iron = getBuffer(consumers, TEX_IRON);
        VertexConsumer gold = getBuffer(consumers, TEX_GOLD);

        drawBox(matrices, iron, -0.02f, 2.36f, 0.45f, 2.02f, 2.44f, 0.55f, light, overlay);

        int segments = 14;
        float centerX = 1.0f;
        float radiusX = 1.04f;
        float radiusY = 0.78f;
        float baseY = 2.42f;

        for (int i = 0; i < segments; i++) {
            float t1 = (float) i / segments;
            float t2 = (float) (i + 1) / segments;
            float a1 = (float) Math.PI * t1;
            float a2 = (float) Math.PI * t2;

            float x1 = centerX - (float) Math.cos(a1) * radiusX;
            float y1 = baseY + (float) Math.sin(a1) * radiusY;
            float x2 = centerX - (float) Math.cos(a2) * radiusX;
            float y2 = baseY + (float) Math.sin(a2) * radiusY;

            drawBox(matrices, iron, Math.min(x1, x2) - 0.02f, Math.min(y1, y2) - 0.035f, 0.46f,
                    Math.max(x1, x2) + 0.02f, Math.max(y1, y2) + 0.035f, 0.54f, light, overlay);

            float midX = (x1 + x2) * 0.5f;
            float midY = (y1 + y2) * 0.5f;
            if (midY > baseY + 0.08f) {
                drawBox(matrices, iron, midX - 0.015f, baseY + 0.02f, 0.485f,
                        midX + 0.015f, midY, 0.515f, light, overlay);
            }
        }

        drawBox(matrices, gold, 0.88f, 3.12f, 0.45f, 1.12f, 3.32f, 0.55f, light, overlay);
        drawBox(matrices, gold, 0.96f, 3.32f, 0.47f, 1.04f, 3.48f, 0.53f, light, overlay);
        drawBox(matrices, iron, 0.90f, 3.14f, 0.44f, 1.10f, 3.30f, 0.56f, light, overlay);
        drawBox(matrices, gold, 0.94f, 3.18f, 0.43f, 1.06f, 3.26f, 0.57f, light, overlay);
    }

    private void renderGateLeaf(MatrixStack matrices, VertexConsumerProvider consumers,
                                boolean isLeft, int light, int overlay) {
        VertexConsumer iron = getBuffer(consumers, TEX_IRON);
        VertexConsumer gold = getBuffer(consumers, TEX_GOLD);

        float startX = isLeft ? 0.02f : 0.01f;
        float endX = isLeft ? 0.99f : 0.98f;
        float hingeX = isLeft ? 0.02f : 0.93f;
        float meetX = isLeft ? 0.93f : 0.01f;

        drawBox(matrices, iron, hingeX, 0.04f, 0.46f, hingeX + 0.055f, 2.08f, 0.54f, light, overlay);
        drawBox(matrices, iron, meetX, 0.04f, 0.46f, meetX + 0.055f, 2.26f, 0.54f, light, overlay);

        drawBox(matrices, iron, startX, 0.06f, 0.46f, endX, 0.14f, 0.54f, light, overlay);
        drawBox(matrices, iron, startX, 0.52f, 0.465f, endX, 0.59f, 0.535f, light, overlay);
        drawBox(matrices, iron, startX, 1.18f, 0.47f, endX, 1.24f, 0.53f, light, overlay);
        drawBox(matrices, iron, startX, 1.96f, 0.46f, endX, 2.04f, 0.54f, light, overlay);

        drawBox(matrices, iron, startX + 0.04f, 0.14f, 0.48f, endX - 0.04f, 0.52f, 0.52f, light, overlay);

        int barCount = 5;
        for (int i = 0; i < barCount; i++) {
            float t = (float) (i + 1) / (barCount + 1);
            float bx = startX + (endX - startX) * t;
            float topH = isLeft ? (2.06f + t * 0.24f) : (2.30f - t * 0.24f);

            drawBox(matrices, iron, bx - 0.02f, 0.52f, 0.48f, bx + 0.02f, topH, 0.52f, light, overlay);
            drawBox(matrices, iron, bx - 0.032f, topH - 0.02f, 0.468f, bx + 0.032f, topH + 0.025f, 0.532f, light, overlay);
            drawBox(matrices, gold, bx - 0.025f, topH + 0.025f, 0.475f, bx + 0.025f, topH + 0.10f, 0.525f, light, overlay);
            drawBox(matrices, gold, bx - 0.012f, topH + 0.10f, 0.488f, bx + 0.012f, topH + 0.16f, 0.512f, light, overlay);
        }

        float hBoxX = isLeft ? 0.0f : 0.94f;
        drawBox(matrices, iron, hBoxX, 0.42f, 0.44f, hBoxX + 0.06f, 0.54f, 0.56f, light, overlay);
        drawBox(matrices, iron, hBoxX, 1.56f, 0.44f, hBoxX + 0.06f, 1.68f, 0.56f, light, overlay);

        float lockX = isLeft ? 0.85f : 0.09f;
        drawBox(matrices, gold, lockX, 0.98f, 0.43f, lockX + 0.06f, 1.14f, 0.57f, light, overlay);
        drawBox(matrices, iron, lockX + 0.015f, 0.92f, 0.41f, lockX + 0.045f, 0.99f, 0.43f, light, overlay);
        drawBox(matrices, iron, lockX + 0.015f, 0.92f, 0.57f, lockX + 0.045f, 0.99f, 0.59f, light, overlay);
    }
}
