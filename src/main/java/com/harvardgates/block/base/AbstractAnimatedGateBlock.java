package com.harvardgates.block.base;

import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Base Block trừu tượng cho hệ thống cổng 3D nhiều block (mặc định rộng 4 block thông thủy).
 * Block INDEX = 0 là block neo duy nhất nắm giữ BlockEntity & render toàn bộ cổng + 2 cánh,
 * triệt tiêu hoàn toàn lỗi lệch cánh hoặc vẽ trùng.
 *
 * Quy ước trục ngang chuẩn (đã kiểm chứng cả 4 hướng NORTH/SOUTH/EAST/WEST):
 *   - facing = hướng cổng quay MẶT VỀ PHÍA NGƯỜI ĐẶT.
 *   - spanDir = facing.rotateYCounterclockwise() (hướng sang PHẢI của người đứng nhìn cổng).
 *   - Trong hệ tọa độ Renderer xoay -facing.asRotation(): trục +X cục bộ TRÙNG KHỚP với spanDir!
 */
public abstract class AbstractAnimatedGateBlock extends BlockWithEntity {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty OPEN = Properties.OPEN;
    public static final IntProperty INDEX = IntProperty.of("index", 0, 3);

    // Hitbox khi ĐÓNG: cao 24px (1.5 block) để chặn người chơi và mob không nhảy qua được
    protected static final VoxelShape CLOSED_NORTH_SOUTH = Block.createCuboidShape(0.0, 0.0, 6.0, 16.0, 24.0, 10.0);
    protected static final VoxelShape CLOSED_EAST_WEST = Block.createCuboidShape(6.0, 0.0, 0.0, 10.0, 24.0, 16.0);

    // Hitbox tương tác nhỏ sát bản lề khi cổng MỞ (CollisionShape vẫn là empty!)
    protected static final VoxelShape OPEN_OUTLINE_Z_START = Block.createCuboidShape(0.0, 0.0, 0.0, 4.0, 16.0, 16.0);
    protected static final VoxelShape OPEN_OUTLINE_Z_END = Block.createCuboidShape(12.0, 0.0, 0.0, 16.0, 16.0, 16.0);
    protected static final VoxelShape OPEN_OUTLINE_X_START = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 16.0, 4.0);
    protected static final VoxelShape OPEN_OUTLINE_X_END = Block.createCuboidShape(0.0, 0.0, 12.0, 16.0, 16.0, 16.0);

    protected AbstractAnimatedGateBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(OPEN, false)
                .with(INDEX, 0));
    }

    /** Chiều rộng thông thủy của cổng (mặc định 4 block, tối đa 4 với IntProperty 0..3). */
    public int getGateWidth() {
        return 4;
    }

    public int getTransitionDurationTicks() {
        return 22;
    }

    public float getMaxOpenAngle() {
        return 90.0f;
    }

    protected SoundEvent getOpenSound() {
        return SoundEvents.BLOCK_IRON_DOOR_OPEN;
    }

    protected SoundEvent getCloseSound() {
        return SoundEvents.BLOCK_IRON_DOOR_CLOSE;
    }

    protected abstract BlockEntityType<? extends AbstractGateBlockEntity> getGateBlockEntityType();

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, INDEX);
    }

    @Override
    public BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.ENTITYBLOCK_ANIMATED;
    }

    /** Hướng chạy từ block INDEX=0 sang INDEX=width-1 (khớp tuyệt đối với trục +X trong Renderer). */
    public static Direction getSpanDirection(Direction facing) {
        return facing.rotateYCounterclockwise();
    }

    public BlockPos getAnchorPos(BlockPos pos, BlockState state) {
        Direction spanDir = getSpanDirection(state.get(FACING));
        int idx = state.get(INDEX);
        return pos.offset(spanDir.getOpposite(), idx);
    }

    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        Direction facing = ctx.getHorizontalPlayerFacing().getOpposite();
        Direction spanDir = getSpanDirection(facing);
        World world = ctx.getWorld();
        // Căn giữa cổng quanh block người chơi click (block click là INDEX = 1)
        int clickIndex = getGateWidth() >= 3 ? 1 : 0;
        BlockPos origin = ctx.getBlockPos().offset(spanDir.getOpposite(), clickIndex);

        for (int i = 0; i < getGateWidth(); i++) {
            BlockPos checkPos = origin.offset(spanDir, i);
            if (!world.getBlockState(checkPos).canReplace(ctx) || !world.getWorldBorder().contains(checkPos)) {
                return null;
            }
        }
        return this.getDefaultState()
                .with(FACING, facing)
                .with(OPEN, false)
                .with(INDEX, clickIndex);
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack);
        if (!world.isClient) {
            Direction spanDir = getSpanDirection(state.get(FACING));
            int placedIdx = state.get(INDEX);
            BlockPos origin = pos.offset(spanDir.getOpposite(), placedIdx);
            for (int i = 0; i < getGateWidth(); i++) {
                if (i == placedIdx) {
                    continue;
                }
                BlockPos targetPos = origin.offset(spanDir, i);
                world.setBlockState(targetPos, state.with(INDEX, i), Block.NOTIFY_ALL);
            }
        }
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos,
                              PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }

        BlockPos anchorPos = getAnchorPos(pos, state);
        BlockEntity be = world.getBlockEntity(anchorPos);
        if (!(be instanceof AbstractGateBlockEntity gateBe)) {
            return ActionResult.PASS;
        }

        // Khóa spam click khi cổng đang chạy animation
        if (gateBe.isAnimating()) {
            return ActionResult.CONSUME;
        }

        Direction facing = state.get(FACING);
        Direction spanDir = getSpanDirection(facing);
        boolean newOpen = !gateBe.isOpen();

        // Cập nhật đồng bộ thuộc tính OPEN trên toàn bộ 4 block để va chạm mở/đóng tức thì
        for (int i = 0; i < getGateWidth(); i++) {
            BlockPos p = anchorPos.offset(spanDir, i);
            BlockState s = world.getBlockState(p);
            if (s.getBlock() == this) {
                world.setBlockState(p, s.with(OPEN, newOpen), Block.NOTIFY_ALL);
            }
        }

        gateBe.startTransition(newOpen);

        world.playSound(null, anchorPos.offset(spanDir, getGateWidth() / 2),
                newOpen ? getOpenSound() : getCloseSound(),
                SoundCategory.BLOCKS, 1.0f, newOpen ? 0.88f : 0.78f);

        return ActionResult.CONSUME;
    }

    @Override
    public void onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient) {
            BlockPos anchorPos = getAnchorPos(pos, state);
            Direction spanDir = getSpanDirection(state.get(FACING));
            for (int i = 0; i < getGateWidth(); i++) {
                BlockPos p = anchorPos.offset(spanDir, i);
                if (!p.equals(pos)) {
                    BlockState s = world.getBlockState(p);
                    if (s.getBlock() == this) {
                        world.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
                    }
                }
            }
        }
        super.onBreak(world, pos, state, player);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        if (state.get(OPEN)) {
            return VoxelShapes.empty();
        }
        Direction facing = state.get(FACING);
        return (facing == Direction.NORTH || facing == Direction.SOUTH)
                ? CLOSED_NORTH_SOUTH
                : CLOSED_EAST_WEST;
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        Direction facing = state.get(FACING);
        if (!state.get(OPEN)) {
            return (facing == Direction.NORTH || facing == Direction.SOUTH)
                    ? Block.createCuboidShape(0.0, 0.0, 6.0, 16.0, 16.0, 10.0)
                    : Block.createCuboidShape(6.0, 0.0, 0.0, 10.0, 16.0, 16.0);
        }
        int idx = state.get(INDEX);
        // Khi cổng mở, để lại dải outline dọc 2 bên cạnh bản lề để dễ click đóng lại
        if (idx == 0) {
            return switch (facing) {
                case SOUTH -> OPEN_OUTLINE_Z_START;
                case NORTH -> OPEN_OUTLINE_Z_END;
                case WEST -> OPEN_OUTLINE_X_START;
                default -> OPEN_OUTLINE_X_END;
            };
        }
        if (idx == getGateWidth() - 1) {
            return switch (facing) {
                case SOUTH -> OPEN_OUTLINE_Z_END;
                case NORTH -> OPEN_OUTLINE_Z_START;
                case WEST -> OPEN_OUTLINE_X_END;
                default -> OPEN_OUTLINE_X_START;
            };
        }
        return VoxelShapes.empty();
    }

    @Override
    public BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return state.get(INDEX) == 0 ? checkType(type, getGateBlockEntityType(), AbstractGateBlockEntity::tick) : null;
    }
}
