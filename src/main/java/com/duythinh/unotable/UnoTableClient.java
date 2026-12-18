package com.duythinh.unotable;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;

public class UnoTableClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		BlockEntityRendererFactories.register(UnoTableMod.UNO_TABLE_BLOCK_ENTITY, UnoTableBlockEntityRenderer::new);

		ClientPlayNetworking.registerGlobalReceiver(UnoTableMod.OPEN_COLOR_PICKER_PACKET, (client, handler, buf, responseSender) -> {
			BlockPos pos = buf.readBlockPos();
			boolean isMainHand = buf.readBoolean();
			String cardValue = buf.readString();
			client.execute(() -> client.setScreen(new UnoColorScreen(pos, isMainHand, cardValue)));
		});

		ClientPlayNetworking.registerGlobalReceiver(UnoTableMod.OPEN_BOT_MENU_PACKET, (client, handler, buf, responseSender) -> {
			BlockPos pos = buf.readBlockPos();
			int currentDiff = buf.readInt();
			client.execute(() -> client.setScreen(new UnoBotScreen(pos, currentDiff)));
		});

		ClientPlayNetworking.registerGlobalReceiver(UnoTableMod.OPEN_PROMPT_PACKET, (client, handler, buf, responseSender) -> {
			BlockPos pos = buf.readBlockPos();
			String mode = buf.readString();
			ItemStack cardStack = buf.readItemStack();
			int pendingDraw = buf.readInt();
			client.execute(() -> client.setScreen(new UnoPromptScreen(pos, mode, cardStack, pendingDraw)));
		});
	}
}
