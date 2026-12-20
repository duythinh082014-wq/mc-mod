package com.harvardgates.block.harvard;

import com.harvardgates.block.base.AbstractAnimatedGateBlock;
import com.harvardgates.block.base.AbstractGateBlockEntity;
import com.harvardgates.registry.ModBlockEntities;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

public class HarvardJohnstonGateBlock extends AbstractAnimatedGateBlock {
    public HarvardJohnstonGateBlock(Settings settings) {
        super(settings);
    }

    @Override
    public int getTransitionDurationTicks() {
        return 20;
    }

    @Override
    public float getMaxOpenAngle() {
        return 90.0f;
    }

    @Override
    protected BlockEntityType<? extends AbstractGateBlockEntity> getGateBlockEntityType() {
        return ModBlockEntities.HARVARD_JOHNSTON_GATE_BE;
    }

    @Nullable
    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new HarvardJohnstonGateBlockEntity(pos, state);
    }
}
