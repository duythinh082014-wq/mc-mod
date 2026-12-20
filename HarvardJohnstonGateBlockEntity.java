package com.harvardgates.block.harvard;

import com.harvardgates.block.base.AbstractGateBlockEntity;
import com.harvardgates.registry.ModBlockEntities;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;

public class HarvardJohnstonGateBlockEntity extends AbstractGateBlockEntity {
    public HarvardJohnstonGateBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HARVARD_JOHNSTON_GATE_BE, pos, state, 22, 90.0f);
    }
}
