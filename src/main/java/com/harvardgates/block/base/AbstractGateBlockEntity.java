package com.harvardgates.block.base;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Base BlockEntity quản lý trạng thái mở/đóng, khóa chống spam click (animating),
 * thời gian chuyển động và nội suy góc xoay mượt (ease-in-out cubic).
 */
public abstract class AbstractGateBlockEntity extends BlockEntity {
    private boolean open = false;
    private boolean animating = false;
    private int animationTicks = 0;
    private int durationTicks = 20;     // Mặc định 1.0 giây (20 tick)
    private float maxOpenAngle = 90.0f; // Mặc định 90 độ

    // Nội suy mượt giữa các frame trên Client
    private float prevProgress = 0.0f;
    private float progress = 0.0f;

    public AbstractGateBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
                                   int defaultDurationTicks, float defaultMaxOpenAngle) {
        super(type, pos, state);
        this.durationTicks = Math.max(1, defaultDurationTicks);
        this.maxOpenAngle = defaultMaxOpenAngle;
        if (state.contains(AbstractAnimatedGateBlock.OPEN)) {
            this.open = state.get(AbstractAnimatedGateBlock.OPEN);
            this.progress = this.open ? 1.0f : 0.0f;
            this.prevProgress = this.progress;
        }
    }

    public boolean isOpen() {
        return open;
    }

    public boolean isAnimating() {
        return animating;
    }

    public int getDurationTicks() {
        return durationTicks;
    }

    public void setDurationTicks(int durationTicks) {
        this.durationTicks = Math.max(1, durationTicks);
        markDirty();
    }

    public float getMaxOpenAngle() {
        return maxOpenAngle;
    }

    public void setMaxOpenAngle(float maxOpenAngle) {
        this.maxOpenAngle = maxOpenAngle;
        markDirty();
    }

    public void startTransition(boolean targetOpen) {
        if (this.animating) {
            return;
        }
        this.open = targetOpen;
        this.animating = true;
        this.animationTicks = 0;
        this.progress = targetOpen ? 0.0f : 1.0f;
        this.prevProgress = this.progress;
        markDirty();
        syncToClients();
    }

    public static void tick(World world, BlockPos pos, BlockState state, AbstractGateBlockEntity entity) {
        entity.prevProgress = entity.progress;

        if (!entity.animating) {
            float target = entity.open ? 1.0f : 0.0f;
            entity.progress = target;
            entity.prevProgress = target;
            return;
        }

        entity.animationTicks++;
        float raw = MathHelper.clamp((float) entity.animationTicks / (float) entity.durationTicks, 0.0f, 1.0f);
        entity.progress = entity.open ? raw : (1.0f - raw);

        if (entity.animationTicks >= entity.durationTicks) {
            entity.animating = false;
            entity.progress = entity.open ? 1.0f : 0.0f;
            entity.prevProgress = entity.progress;
            if (!world.isClient) {
                entity.markDirty();
                entity.syncToClients();
            }
        }
    }

    public float getInterpolatedAngle(float tickDelta) {
        float linear = MathHelper.lerp(tickDelta, prevProgress, progress);
        return easeInOutCubic(linear) * maxOpenAngle;
    }

    public static float easeInOutCubic(float t) {
        t = MathHelper.clamp(t, 0.0f, 1.0f);
        if (t < 0.5f) {
            return 4.0f * t * t * t;
        }
        float f = -2.0f * t + 2.0f;
        return 1.0f - (f * f * f) / 2.0f;
    }

    public void syncToClients() {
        if (this.world != null && !this.world.isClient) {
            BlockState state = getCachedState();
            this.world.updateListeners(this.pos, state, state, Block.NOTIFY_ALL);
        }
    }

    @Override
    protected void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putBoolean("Open", open);
        nbt.putBoolean("Animating", animating);
        nbt.putInt("AnimationTicks", animationTicks);
        nbt.putInt("DurationTicks", durationTicks);
        nbt.putFloat("MaxOpenAngle", maxOpenAngle);
        nbt.putFloat("Progress", progress);
    }

    @Override
    public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        this.open = nbt.getBoolean("Open");
        this.animating = nbt.getBoolean("Animating");
        this.animationTicks = nbt.getInt("AnimationTicks");
        if (nbt.contains("DurationTicks")) {
            this.durationTicks = Math.max(1, nbt.getInt("DurationTicks"));
        }
        if (nbt.contains("MaxOpenAngle")) {
            this.maxOpenAngle = nbt.getFloat("MaxOpenAngle");
        }
        if (nbt.contains("Progress")) {
            this.progress = nbt.getFloat("Progress");
            this.prevProgress = this.progress;
        } else {
            this.progress = this.open ? 1.0f : 0.0f;
            this.prevProgress = this.progress;
        }
    }

    @Override
    public NbtCompound toInitialChunkDataNbt() {
        return createNbt();
    }

    @Nullable
    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }
}
