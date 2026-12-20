package com.harvardgates.client.renderer;

import com.harvardgates.HarvardGatesMod;
import com.harvardgates.block.harvard.HarvardJohnstonGateBlockEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/**
 * Renderer hoành tráng cho Cổng Đại học Harvard (Harvard Johnston Gate):
 *   - Khẩu độ thông thủy rộng 4 block (x = 0..4), cao 3.6 block
 *   - 2 trụ gạch đỏ lớn (0.9×0.9, cao 4.38 block) + bệ & chóp đá vôi trắng + đèn cổ điển phát sáng (lên tới 5.45 block)
 *   - Vòm sắt rèn đen uốn cong hoành tráng có nan dọc, hoa văn & huy hiệu vàng Harvard trên đỉnh
 *   - 2 cánh sắt rèn đen lớn (mỗi cánh rộng ~2.0 block), xoay đối xứng mượt quanh trục bản lề 2 bên trụ
 *
 * Tất cả các lời gọi drawBox được gom theo từng Pass Texture riêng biệt để hiển thị chuẩn màu sắt đen, gạch đỏ, đá trắng, vàng.
 */
public class HarvardJohnstonGateRenderer extends AbstractGateBlockEntityRenderer<HarvardJohnstonGateBlockEntity> {
    private static final Identifier TEX_LIMESTONE = HarvardGatesMod.id("textures/block/harvard_limestone.png");
    private static final Identifier TEX_BRICK = HarvardGatesMod.id("textures/block/harvard_brick.png");
    private static final Identifier TEX_IRON = HarvardGatesMod.id("textures/block/harvard_iron.png");
    private static final Identifier TEX_GOLD = HarvardGatesMod.id("textures/block/harvard_gold.png");
    private static final Identifier TEX_LANTERN = HarvardGatesMod.id("textures/block/harvard_lantern.png");

    // Tọa độ X bắt đầu 2 trụ gạch lớn ngoài rìa 4 block thông thủy (x = 0..4)
    private static final float LEFT_PILLAR_X = -0.92f;
    private static final float RIGHT_PILLAR_X = 4.02f;
    private static final float PILLAR_W = 0.90f;

    public HarvardJohnstonGateRenderer(BlockEntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    protected void renderGate(HarvardJohnstonGateBlockEntity entity, float angleDegrees,
                              float tickDelta, MatrixStack matrices, VertexConsumerProvider consumers,
                              int light, int overlay) {
        // PASS 1: Đá vôi trắng (bệ chân trụ, gờ chỉ, chóp trụ)
        VertexConsumer stone = getBuffer(consumers, TEX_LIMESTONE);
        drawPillarStone(matrices, stone, LEFT_PILLAR_X, light, overlay);
        drawPillarStone(matrices, stone, RIGHT_PILLAR_X, light, overlay);

        // PASS 2: Gạch đỏ Harvard (thân trụ + nền huy hiệu giữa đỉnh vòm)
        VertexConsumer brick = getBuffer(consumers, TEX_BRICK);
        drawPillarBrick(matrices, brick, LEFT_PILLAR_X, light, overlay);
        drawPillarBrick(matrices, brick, RIGHT_PILLAR_X, light, overlay);
        drawBox(matrices, brick, 1.76f, 4.92f, 0.45f, 2.24f, 5.40f, 0.55f, light, overlay);

        // PASS 3: Kính đèn phát sáng ấm (MAX_LIGHT)
        VertexConsumer lantern = getBuffer(consumers, TEX_LANTERN);
        int fullLight = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        drawLanternGlass(matrices, lantern, LEFT_PILLAR_X + PILLAR_W / 2.0f, fullLight, overlay);
        drawLanternGlass(matrices, lantern, RIGHT_PILLAR_X + PILLAR_W / 2.0f, fullLight, overlay);

        // PASS 4: Sắt rèn đen (lồng đèn, khung vòm trên, 2 cánh cổng lớn xoay quanh bản lề)
        VertexConsumer iron = getBuffer(consumers, TEX_IRON);
        drawLanternFrame(matrices, iron, LEFT_PILLAR_X + PILLAR_W / 2.0f, light, overlay);
        drawLanternFrame(matrices, iron, RIGHT_PILLAR_X + PILLAR_W / 2.0f, light, overlay);
        drawOverheadArchIron(matrices, iron, light, overlay);

        // Cánh TRÁI (bản lề sát trụ trái tại x = 0.02, z = 0.50)
        matrices.push();
        matrices.translate(0.02, 0.0, 0.5);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-angleDegrees));
        matrices.translate(-0.02, 0.0, -0.5);
        drawLeafIron(matrices, iron, true, light, overlay);
        matrices.pop();

        // Cánh PHẢI (bản lề sát trụ phải tại x = 3.98, z = 0.50)
        matrices.push();
        matrices.translate(3.98, 0.0, 0.5);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(angleDegrees));
        matrices.translate(-3.98, 0.0, -0.5);
        drawLeafIron(matrices, iron, false, light, overlay);
        matrices.pop();

        // PASS 5: Đồng vàng cổ (đỉnh đèn, huy hiệu, mũi nhọn spearhead, tay nắm/khóa trên 2 cánh)
        VertexConsumer gold = getBuffer(consumers, TEX_GOLD);
        drawLanternFinial(matrices, gold, LEFT_PILLAR_X + PILLAR_W / 2.0f, light, overlay);
        drawLanternFinial(matrices, gold, RIGHT_PILLAR_X + PILLAR_W / 2.0f, light, overlay);
        drawOverheadArchGold(matrices, gold, light, overlay);

        matrices.push();
        matrices.translate(0.02, 0.0, 0.5);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-angleDegrees));
        matrices.translate(-0.02, 0.0, -0.5);
        drawLeafGold(matrices, gold, true, light, overlay);
        matrices.pop();

        matrices.push();
        matrices.translate(3.98, 0.0, 0.5);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(angleDegrees));
        matrices.translate(-3.98, 0.0, -0.5);
        drawLeafGold(matrices, gold, false, light, overlay);
        matrices.pop();
    }

    private void drawPillarStone(MatrixStack matrices, VertexConsumer c, float x, int light, int overlay) {
        float zMin = 0.05f;
        float zMax = 0.95f;
        // Bệ đá vôi nhiều bậc chân trụ
        drawBox(matrices, c, x - 0.10f, 0.0f, zMin - 0.10f, x + PILLAR_W + 0.10f, 0.42f, zMax + 0.10f, light, overlay);
        drawBox(matrices, c, x - 0.05f, 0.42f, zMin - 0.05f, x + PILLAR_W + 0.05f, 0.58f, zMax + 0.05f, light, overlay);
        // Gờ đá ngang giữa thân trụ
        drawBox(matrices, c, x - 0.03f, 2.25f, zMin - 0.03f, x + PILLAR_W + 0.03f, 2.39f, zMax + 0.03f, light, overlay);
        // Chóp đá trắng (cornice nhiều bậc)
        drawBox(matrices, c, x - 0.06f, 3.88f, zMin - 0.06f, x + PILLAR_W + 0.06f, 4.04f, zMax + 0.06f, light, overlay);
        drawBox(matrices, c, x - 0.13f, 4.04f, zMin - 0.13f, x + PILLAR_W + 0.13f, 4.22f, zMax + 0.13f, light, overlay);
        drawBox(matrices, c, x + 0.08f, 4.22f, zMin + 0.08f, x + PILLAR_W - 0.08f, 4.38f, zMax - 0.08f, light, overlay);
    }

    private void drawPillarBrick(MatrixStack matrices, VertexConsumer c, float x, int light, int overlay) {
        float zMin = 0.06f;
        float zMax = 0.94f;
        drawBox(matrices, c, x, 0.58f, zMin, x + PILLAR_W, 3.88f, zMax, light, overlay);
    }

    private void drawLanternGlass(MatrixStack matrices, VertexConsumer c, float cx, int fullLight, int overlay) {
        float cz = 0.50f;
        drawBox(matrices, c, cx - 0.17f, 4.70f, cz - 0.17f, cx + 0.17f, 5.14f, cz + 0.17f, fullLight, overlay);
    }

    private void drawLanternFrame(MatrixStack matrices, VertexConsumer c, float cx, int light, int overlay) {
        float cz = 0.50f;
        // Chân đế đèn sắt
        drawBox(matrices, c, cx - 0.10f, 4.38f, cz - 0.10f, cx + 0.10f, 4.60f, cz + 0.10f, light, overlay);
        drawBox(matrices, c, cx - 0.22f, 4.60f, cz - 0.22f, cx + 0.22f, 4.70f, cz + 0.22f, light, overlay);
        // 4 cột khung góc lồng đèn
        drawBox(matrices, c, cx - 0.20f, 4.70f, cz - 0.20f, cx - 0.15f, 5.14f, cz - 0.15f, light, overlay);
        drawBox(matrices, c, cx + 0.15f, 4.70f, cz - 0.20f, cx + 0.20f, 5.14f, cz - 0.15f, light, overlay);
        drawBox(matrices, c, cx - 0.20f, 4.70f, cz + 0.15f, cx - 0.15f, 5.14f, cz + 0.20f, light, overlay);
        drawBox(matrices, c, cx + 0.15f, 4.70f, cz + 0.15f, cx + 0.20f, 5.14f, cz + 0.20f, light, overlay);
        // Mái đèn chóp cổ điển
        drawBox(matrices, c, cx - 0.26f, 5.14f, cz - 0.26f, cx + 0.26f, 5.24f, cz + 0.26f, light, overlay);
        drawBox(matrices, c, cx - 0.14f, 5.24f, cz - 0.14f, cx + 0.14f, 5.34f, cz + 0.14f, light, overlay);
    }

    private void drawLanternFinial(MatrixStack matrices, VertexConsumer c, float cx, int light, int overlay) {
        float cz = 0.50f;
        drawBox(matrices, c, cx - 0.05f, 5.34f, cz - 0.05f, cx + 0.05f, 5.48f, cz + 0.05f, light, overlay);
    }

    private void drawOverheadArchIron(MatrixStack matrices, VertexConsumer c, int light, int overlay) {
        // 2 dầm ngang transom liên kết 2 trụ gạch lớn
        drawBox(matrices, c, -0.02f, 3.60f, 0.44f, 4.02f, 3.70f, 0.56f, light, overlay);
        drawBox(matrices, c, -0.02f, 3.84f, 0.45f, 4.02f, 3.92f, 0.55f, light, overlay);

        // Hàng nan dọc nhỏ giữa 2 dầm ngang
        for (int i = 1; i < 16; i++) {
            float bx = i * 0.25f;
            drawBox(matrices, c, bx - 0.018f, 3.70f, 0.48f, bx + 0.018f, 3.84f, 0.52f, light, overlay);
        }

        // Cung vòm sắt uốn cong hoành tráng (22 đoạn mượt)
        int segments = 22;
        float centerX = 2.0f;
        float radiusX = 2.04f;
        float radiusY = 1.24f;
        float baseY = 3.90f;

        for (int i = 0; i < segments; i++) {
            float t1 = (float) i / segments;
            float t2 = (float) (i + 1) / segments;
            float a1 = (float) Math.PI * t1;
            float a2 = (float) Math.PI * t2;

            float x1 = centerX - (float) Math.cos(a1) * radiusX;
            float y1 = baseY + (float) Math.sin(a1) * radiusY;
            float x2 = centerX - (float) Math.cos(a2) * radiusX;
            float y2 = baseY + (float) Math.sin(a2) * radiusY;

            // Thanh viền ngoài dày
            drawBox(matrices, c, Math.min(x1, x2) - 0.03f, Math.min(y1, y2) - 0.045f, 0.45f,
                    Math.max(x1, x2) + 0.03f, Math.max(y1, y2) + 0.045f, 0.55f, light, overlay);

            // Thanh vòm trong song song
            float ix1 = centerX - (float) Math.cos(a1) * (radiusX - 0.16f);
            float iy1 = baseY + (float) Math.sin(a1) * (radiusY - 0.16f);
            float ix2 = centerX - (float) Math.cos(a2) * (radiusX - 0.16f);
            float iy2 = baseY + (float) Math.sin(a2) * (radiusY - 0.16f);
            drawBox(matrices, c, Math.min(ix1, ix2) - 0.02f, Math.min(iy1, iy2) - 0.025f, 0.47f,
                    Math.max(ix1, ix2) + 0.02f, Math.max(iy1, iy2) + 0.025f, 0.53f, light, overlay);

            // Nan dọc trang trí trong vòm
            float midX = (x1 + x2) * 0.5f;
            float midY = (y1 + y2) * 0.5f;
            if (midY > baseY + 0.12f) {
                drawBox(matrices, c, midX - 0.018f, baseY + 0.02f, 0.482f,
                        midX + 0.018f, midY, 0.518f, light, overlay);
            }
        }
    }

    private void drawOverheadArchGold(MatrixStack matrices, VertexConsumer c, int light, int overlay) {
        // Viền vàng quanh huy hiệu Harvard giữa đỉnh vòm
        drawBox(matrices, c, 1.72f, 4.88f, 0.43f, 2.28f, 4.94f, 0.57f, light, overlay);
        drawBox(matrices, c, 1.72f, 5.38f, 0.43f, 2.28f, 5.44f, 0.57f, light, overlay);
        drawBox(matrices, c, 1.72f, 4.94f, 0.43f, 1.78f, 5.38f, 0.57f, light, overlay);
        drawBox(matrices, c, 2.22f, 4.94f, 0.43f, 2.28f, 5.38f, 0.57f, light, overlay);
        // Chóp vàng trên đỉnh vòm
        drawBox(matrices, c, 1.94f, 5.44f, 0.46f, 2.06f, 5.66f, 0.54f, light, overlay);
        drawBox(matrices, c, 1.97f, 5.66f, 0.48f, 2.03f, 5.82f, 0.52f, light, overlay);
    }

    private void drawLeafIron(MatrixStack matrices, VertexConsumer c, boolean isLeft, int light, int overlay) {
        float startX = isLeft ? 0.02f : 2.01f;
        float endX = isLeft ? 1.99f : 3.98f;
        float hingeX = isLeft ? 0.02f : 3.90f;
        float meetX = isLeft ? 1.91f : 2.01f;

        // Cột khung đứng ngoài (bản lề) & trong (mép gặp nhau)
        drawBox(matrices, c, hingeX, 0.05f, 0.45f, hingeX + 0.08f, 3.24f, 0.55f, light, overlay);
        drawBox(matrices, c, meetX, 0.05f, 0.45f, meetX + 0.08f, 3.48f, 0.55f, light, overlay);

        // Các thanh ngang chắc chắn
        drawBox(matrices, c, startX, 0.06f, 0.45f, endX, 0.16f, 0.55f, light, overlay);
        drawBox(matrices, c, startX, 0.78f, 0.455f, endX, 0.87f, 0.545f, light, overlay);
        drawBox(matrices, c, startX, 1.88f, 0.46f, endX, 1.96f, 0.54f, light, overlay);
        drawBox(matrices, c, startX, 3.06f, 0.45f, endX, 3.16f, 0.55f, light, overlay);

        // Tấm thép đặc phía dưới cánh cổng (kick-plate)
        drawBox(matrices, c, startX + 0.05f, 0.16f, 0.48f, endX - 0.05f, 0.78f, 0.52f, light, overlay);

        // 8 nan dọc sắt rèn đen cao vút
        int barCount = 8;
        for (int i = 0; i < barCount; i++) {
            float t = (float) (i + 1) / (barCount + 1);
            float bx = startX + (endX - startX) * t;
            float topH = isLeft ? (3.18f + t * 0.28f) : (3.46f - t * 0.28f);
            drawBox(matrices, c, bx - 0.024f, 0.78f, 0.478f, bx + 0.024f, topH, 0.522f, light, overlay);
            drawBox(matrices, c, bx - 0.036f, topH - 0.02f, 0.464f, bx + 0.036f, topH + 0.03f, 0.536f, light, overlay);
        }

        // Bản lề sắt nổi gắn trụ gạch
        float hBoxX = isLeft ? 0.0f : 3.92f;
        drawBox(matrices, c, hBoxX, 0.62f, 0.43f, hBoxX + 0.08f, 0.80f, 0.57f, light, overlay);
        drawBox(matrices, c, hBoxX, 1.84f, 0.43f, hBoxX + 0.08f, 2.02f, 0.57f, light, overlay);
        drawBox(matrices, c, hBoxX, 2.94f, 0.43f, hBoxX + 0.08f, 3.12f, 0.57f, light, overlay);
    }

    private void drawLeafGold(MatrixStack matrices, VertexConsumer c, boolean isLeft, int light, int overlay) {
        float startX = isLeft ? 0.02f : 2.01f;
        float endX = isLeft ? 1.99f : 3.98f;

        // Mũi nhọn vàng spearhead trên đỉnh từng nan sắt
        int barCount = 8;
        for (int i = 0; i < barCount; i++) {
            float t = (float) (i + 1) / (barCount + 1);
            float bx = startX + (endX - startX) * t;
            float topH = isLeft ? (3.18f + t * 0.28f) : (3.46f - t * 0.28f);
            drawBox(matrices, c, bx - 0.030f, topH + 0.03f, 0.470f, bx + 0.030f, topH + 0.14f, 0.530f, light, overlay);
            drawBox(matrices, c, bx - 0.015f, topH + 0.14f, 0.485f, bx + 0.015f, topH + 0.22f, 0.515f, light, overlay);
        }

        // Khóa và tay nắm đồng vàng gần giữa cổng
        float lockX = isLeft ? 1.80f : 2.10f;
        drawBox(matrices, c, lockX, 1.38f, 0.42f, lockX + 0.10f, 1.62f, 0.58f, light, overlay);
        drawBox(matrices, c, lockX + 0.02f, 1.24f, 0.39f, lockX + 0.08f, 1.38f, 0.42f, light, overlay);
        drawBox(matrices, c, lockX + 0.02f, 1.24f, 0.58f, lockX + 0.08f, 1.38f, 0.61f, light, overlay);
    }
}
