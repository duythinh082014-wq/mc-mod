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
import net.minecraft.state.property.EnumProperty;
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
 * Base Block trừu tượng cho mọi loại cổng 3D có animation mở/đóng.
 * Để thêm cổng mới: kế thừa lớp này + AbstractGateBlockEntity + AbstractGateBlockEntityRenderer.
 */
public abstract class AbstractAnimatedGateBlock extends BlockWithEntity {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty OPEN = Properties.OPEN;
    public static final EnumProperty<GatePart> PART = EnumProperty.of("part", GatePart.class);

    protected static final VoxelShape CLOSED_NORTH_SOUTH = Block.createCuboidShape(0.0, 0.0, 6.5, 16.0, 16.0, 9.5);
    protected static final VoxelShape CLOSED_EAST_WEST = Block.createCuboidShape(6.5, 0.0, 0.0, 9.5, 16.0, 16.0);

    protected static final VoxelShape OPEN_OUTLINE_NORTH_LEFT = Block.createCuboidShape(0.0, 0.0, 0.0, 3.0, 16.0, 16.0);
    protected static final VoxelShape OPEN_OUTLINE_NORTH_RIGHT = Block.createCuboidShape(13.0, 0.0, 0.0, 16.0, 16.0, 16.0);
    protected static final VoxelShape OPEN_OUTLINE_SOUTH_LEFT = Block.createCuboidShape(13.0, 0.0, 0.0, 16.0, 16.0, 16.0);
    protected static final VoxelShape OPEN_OUTLINE_SOUTH_RIGHT = Block.createCuboidShape(0.0, 0.0, 0.0, 3.0, 16.0, 16.0);
    protected static final VoxelShape OPEN_OUTLINE_EAST_LEFT = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 16.0, 3.0);
    protected static final VoxelShape OPEN_OUTLINE_EAST_RIGHT = Block.createCuboidShape(0.0, 0.0, 13.0, 16.0, 16.0, 16.0);
    protected static final VoxelShape OPEN_OUTLINE_WEST_LEFT = Block.createCuboidShape(0.0, 0.0, 13.0, 16.0, 16.0, 16.0);
    protected static final VoxelShape OPEN_OUTLINE_WEST_RIGHT = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 16.0, 3.0);

    protected AbstractAnimatedGateBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(OPEN, false)
                .with(PART, GatePart.LEFT));
    }

    public boolean isDoubleGate() {
        return true;
    }

    public int getTransitionDurationTicks() {
        return 20;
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
        builder.add(FACING, OPEN, PART);
    }

    @Override
    public BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.ENTITYBLOCK_ANIMATED;
    }

    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        Direction facing = ctx.getHorizontalPlayerFacing().getOpposite();
        if (isDoubleGate()) {
            BlockPos rightPos = ctx.getBlockPos().offset(facing.rotateYClockwise());
            World world = ctx.getWorld();
            if (!world.getBlockState(rightPos).canReplace(ctx) || !world.getWorldBorder().contains(rightPos)) {
                return null;
            }
        }
        return this.getDefaultState()
                .with(FACING, facing)
                .with(OPEN, false)
                .with(PART, GatePart.LEFT);
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack);
        if (!world.isClient && isDoubleGate() && state.get(PART) == GatePart.LEFT) {
            BlockPos rightPos = pos.offset(state.get(FACING).rotateYClockwise());
            world.setBlockState(rightPos, state.with(PART, GatePart.RIGHT), Block.NOTIFY_ALL);
        }
    }

    public BlockPos getPartnerPos(BlockPos pos, BlockState state) {
        Direction facing = state.get(FACING);
        if (state.get(PART) == GatePart.LEFT) {
            return pos.offset(facing.rotateYClockwise());
        } else {
            return pos.offset(facing.rotateYCounterclockwise());
        }
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos,
                              PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }

        BlockEntity be = world.getBlockEntity(pos);
        if (!(be instanceof AbstractGateBlockEntity gateBe)) {
            return ActionResult.PASS;
        }

        BlockPos partnerPos = isDoubleGate() ? getPartnerPos(pos, state) : null;
        AbstractGateBlockEntity partnerBe = null;
        if (partnerPos != null) {
            BlockEntity pbe = world.getBlockEntity(partnerPos);
            if (pbe instanceof AbstractGateBlockEntity pGateBe) {
                partnerBe = pGateBe;
            }
        }

        // Khóa spam click khi cổng đang chạy animation
        if (gateBe.isAnimating() || (partnerBe != null && partnerBe.isAnimating())) {
            return ActionResult.CONSUME;
        }

        boolean newOpen = !state.get(OPEN);

        world.setBlockState(pos, state.with(OPEN, newOpen), Block.NOTIFY_ALL);
        gateBe.startTransition(newOpen);

        if (partnerPos != null && partnerBe != null) {
            BlockState partnerState = world.getBlockState(partnerPos);
            if (partnerState.getBlock() == this) {
                world.setBlockState(partnerPos, partnerState.with(OPEN, newOpen), Block.NOTIFY_ALL);
                partnerBe.startTransition(newOpen);
            }
        }

        world.playSound(null, pos, newOpen ? getOpenSound() : getCloseSound(),
                SoundCategory.BLOCKS, 1.0f, newOpen ? 0.95f : 0.85f);

        return ActionResult.CONSUME;
    }

    @Override
    public void onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient && isDoubleGate()) {
            BlockPos partnerPos = getPartnerPos(pos, state);
            BlockState partnerState = world.getBlockState(partnerPos);
            if (partnerState.getBlock() == this && partnerState.get(PART) == state.get(PART).opposite()) {
                world.setBlockState(partnerPos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
            }
        }
        super.onBreak(world, pos, state, player);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        if (state.get(OPEN)) {
            return VoxelShapes.empty();
        }
        return getClosedShape(state.get(FACING));
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        Direction facing = state.get(FACING);
        if (!state.get(OPEN)) {
            return getClosedShape(facing);
        }
        GatePart part = state.get(PART);
        return switch (facing) {
            case SOUTH -> part == GatePart.LEFT ? OPEN_OUTLINE_SOUTH_LEFT : OPEN_OUTLINE_SOUTH_RIGHT;
            case EAST -> part == GatePart.LEFT ? OPEN_OUTLINE_EAST_LEFT : OPEN_OUTLINE_EAST_RIGHT;
            case WEST -> part == GatePart.LEFT ? OPEN_OUTLINE_WEST_LEFT : OPEN_OUTLINE_WEST_RIGHT;
            default -> part == GatePart.LEFT ? OPEN_OUTLINE_NORTH_LEFT : OPEN_OUTLINE_NORTH_RIGHT;
        };
    }

    protected VoxelShape getClosedShape(Direction facing) {
        return (facing == Direction.NORTH || facing == Direction.SOUTH)
                ? CLOSED_NORTH_SOUTH
                : CLOSED_EAST_WEST;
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
        return checkType(type, getGateBlockEntityType(), AbstractGateBlockEntity::tick);
    }
}
