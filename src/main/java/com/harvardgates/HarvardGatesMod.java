package com.harvardgates;

import com.harvardgates.registry.ModBlockEntities;
import com.harvardgates.registry.ModBlocks;
import com.harvardgates.registry.ModItemGroups;
import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HarvardGatesMod implements ModInitializer {
    public static final String MOD_ID = "harvardgates";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModBlocks.registerModBlocks();
        ModBlockEntities.registerBlockEntities();
        ModItemGroups.registerItemGroups();
        LOGGER.info("Initialized {} successfully!", MOD_ID);
    }

    public static Identifier id(String path) {
        return new Identifier(MOD_ID, path);
    }
}
