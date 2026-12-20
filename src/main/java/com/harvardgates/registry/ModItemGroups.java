package com.harvardgates.registry;

import com.harvardgates.HarvardGatesMod;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;

public class ModItemGroups {
    public static final ItemGroup HARVARD_GATES_GROUP = Registry.register(
            Registries.ITEM_GROUP,
            HarvardGatesMod.id("harvard_gates"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemgroup.harvardgates.main"))
                    .icon(() -> new ItemStack(ModBlocks.HARVARD_JOHNSTON_GATE))
                    .entries((displayContext, entries) -> {
                        entries.add(ModBlocks.HARVARD_JOHNSTON_GATE);
                    })
                    .build()
    );

    public static void registerItemGroups() {
        HarvardGatesMod.LOGGER.info("Registering item groups for {}", HarvardGatesMod.MOD_ID);
    }
}
