package com.duythinh.unotable;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;

public class UnoTableClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		BlockEntityRendererFactories.register(UnoTableMod.UNO_TABLE_BLOCK_ENTITY, UnoTableBlockEntityRenderer::new);
	}
}
