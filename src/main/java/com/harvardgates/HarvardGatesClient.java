package com.harvardgates;

import com.harvardgates.client.renderer.HarvardJohnstonGateRenderer;
import com.harvardgates.registry.ModBlockEntities;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;

public class HarvardGatesClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockEntityRendererFactories.register(
                ModBlockEntities.HARVARD_JOHNSTON_GATE_BE,
                HarvardJohnstonGateRenderer::new
        );
    }
}
