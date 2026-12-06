package com.ccparking.client;

import com.ccparking.ModContent;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;

public class CCParkingClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        HandledScreens.register(ModContent.PAYMENT_SCREEN_HANDLER, PaymentScreen::new);
        HandledScreens.register(ModContent.WRENCH_SCREEN_HANDLER, WrenchScreen::new);
        BlockEntityRendererFactories.register(ModContent.BARRIER_ENTITY, ParkingBarrierRenderer::new);
    }
}
