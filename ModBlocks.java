package com.harvardgates.registry;

import com.harvardgates.HarvardGatesMod;
import com.harvardgates.block.harvard.HarvardJohnstonGateBlock;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;

public class ModBlocks {
    public static final Block HARVARD_JOHNSTON_GATE = registerBlock(
            "harvard_johnston_gate",
            new HarvardJohnstonGateBlock(FabricBlockSettings.copyOf(Blocks.IRON_BARS)
                    .strength(4.0f, 8.0f)
                    .sounds(BlockSoundGroup.METAL)
                    .nonOpaque()
                    .requiresTool())
    );

    private static Block registerBlock(String name, Block block) {
        registerBlockItem(name, block);
        return Registry.register(Registries.BLOCK, HarvardGatesMod.id(name), block);
    }

    private static Item registerBlockItem(String name, Block block) {
        return Registry.register(
                Registries.ITEM,
                HarvardGatesMod.id(name),
                new BlockItem(block, new FabricItemSettings())
        );
    }

    public static void registerModBlocks() {
        HarvardGatesMod.LOGGER.info("Registering blocks for {}", HarvardGatesMod.MOD_ID);
    }
}
