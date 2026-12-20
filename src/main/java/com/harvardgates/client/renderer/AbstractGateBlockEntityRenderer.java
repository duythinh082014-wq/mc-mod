package com.harvardgates.client.renderer;

import com.harvardgates.block.base.AbstractAnimatedGateBlock;
import com.harvardgates.block.base.AbstractGateBlockEntity;
import com.harvardgates.block.base.GatePart;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public abstract class AbstractGateBlockEntityRenderer<T extends AbstractGateBlockEntity> implements BlockEntityRenderer<T> {

    protected AbstractGateBlockEntityRenderer(BlockEntityRendererFactory.Context ctx) {
    }

    @Override
    public void render(T entity, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertexConsumers, int light, int overlay) {
        BlockState state = entity.getCachedState();
        if (!(state.getBlock() instanceof AbstractAnimatedGateBlock)) {
            return;
        }

        Direction facing = state.get(AbstractAnimatedGateBlock.FACING);
        GatePart part = state.get(AbstractAnimatedGateBlock.PART);
        float angle = entity.getInterpolatedAngle(tickDelta);

        matrices.push();
        matrices.translate(0.5, 0.0, 0.5);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-facing.asRotation()));
        matrices.translate(-0.5, 0.0, -0.5);

        renderGate(entity, part, angle, tickDelta, matrices, vertexConsumers, light, overlay);

        matrices.pop();
    }

    protected abstract void renderGate(T entity, GatePart part, float angleDegrees, float tickDelta,
                                       MatrixStack matrices, VertexConsumerProvider vertexConsumers,
                                       int light, int overlay);

    @Override
    public boolean rendersOutsideBoundingBox(T blockEntity) {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return 128;
    }

    protected VertexConsumer getBuffer(VertexConsumerProvider consumers, Identifier texture) {
        return consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(texture));
    }

    protected void drawBox(MatrixStack matrices, VertexConsumer consumer,
                           float x1, float y1, float z1,
                           float x2, float y2, float z2,
                           int light, int overlay) {
        drawBox(matrices, consumer, x1, y1, z1, x2, y2, z2, 1.0f, 1.0f, 1.0f, 1.0f, light, overlay);
    }

    protected void drawBox(MatrixStack matrices, VertexConsumer consumer,
                           float x1, float y1, float z1,
                           float x2, float y2, float z2,
                           float r, float g, float b, float a,
                           int light, int overlay) {
        float minX = Math.min(x1, x2);
        float maxX = Math.max(x1, x2);
        float minY = Math.min(y1, y2);
        float maxY = Math.max(y1, y2);
        float minZ = Math.min(z1, z2);
        float maxZ = Math.max(z1, z2);

        MatrixStack.Entry entry = matrices.peek();
        Matrix4f posMat = entry.getPositionMatrix();
        Matrix3f normMat = entry.getNormalMatrix();

        float uScale = Math.max(0.25f, (maxX - minX));
        float vScale = Math.max(0.25f, (maxY - minY));
        float dScale = Math.max(0.25f, (maxZ - minZ));

        quad(consumer, posMat, normMat,
                minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ,
                0, 0, uScale, vScale, 0, 0, 1, r, g, b, a, light, overlay);
        quad(consumer, posMat, normMat,
                maxX, minY, minZ, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ,
                0, 0, uScale, vScale, 0, 0, -1, r, g, b, a, light, overlay);
        quad(consumer, posMat, normMat,
                maxX, minY, maxZ, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ,
                0, 0, dScale, vScale, 1, 0, 0, r, g, b, a, light, overlay);
        quad(consumer, posMat, normMat,
                minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ,
                0, 0, dScale, vScale, -1, 0, 0, r, g, b, a, light, overlay);
        quad(consumer, posMat, normMat,
                minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, minX, maxY, minZ,
                0, 0, uScale, dScale, 0, 1, 0, r, g, b, a, light, overlay);
        quad(consumer, posMat, normMat,
                minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ,
                0, 0, uScale, dScale, 0, -1, 0, r, g, b, a, light, overlay);
    }

    private void quad(VertexConsumer consumer, Matrix4f posMat, Matrix3f normMat,
                      float x1, float y1, float z1,
                      float x2, float y2, float z2,
                      float x3, float y3, float z3,
                      float x4, float y4, float z4,
                      float u1, float v1, float u2, float v2,
                      float nx, float ny, float nz,
                      float r, float g, float b, float a,
                      int light, int overlay) {
        consumer.vertex(posMat, x1, y1, z1).color(r, g, b, a).texture(u1, v2).overlay(overlay).light(light).normal(normMat, nx, ny, nz).next();
        consumer.vertex(posMat, x2, y2, z2).color(r, g, b, a).texture(u2, v2).overlay(overlay).light(light).normal(normMat, nx, ny, nz).next();
        consumer.vertex(posMat, x3, y3, z3).color(r, g, b, a).texture(u2, v1).overlay(overlay).light(light).normal(normMat, nx, ny, nz).next();
        consumer.vertex(posMat, x4, y4, z4).color(r, g, b, a).texture(u1, v1).overlay(overlay).light(light).normal(normMat, nx, ny, nz).next();
    }
}
