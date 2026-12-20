package com.harvardgates.registry;

import com.harvardgates.HarvardGatesMod;
import com.harvardgates.block.harvard.HarvardJohnstonGateBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public class ModBlockEntities {
    public static final BlockEntityType<HarvardJohnstonGateBlockEntity> HARVARD_JOHNSTON_GATE_BE =
            Registry.register(
                    Registries.BLOCK_ENTITY_TYPE,
                    HarvardGatesMod.id("harvard_johnston_gate_be"),
                    FabricBlockEntityTypeBuilder.create(
                            HarvardJohnstonGateBlockEntity::new,
                            ModBlocks.HARVARD_JOHNSTON_GATE
                    ).build()
            );

    public static void registerBlockEntities() {
        HarvardGatesMod.LOGGER.info("Registering block entities for {}", HarvardGatesMod.MOD_ID);
    }
}
