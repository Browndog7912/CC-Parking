package com.ccparking.fabric;

import com.ccparking.ClientPlatform;
import com.ccparking.ModContent;
import com.ccparking.client.ParkingBarrierRenderer;
import com.ccparking.client.PaymentScreen;
import com.ccparking.client.WrenchScreen;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public class CCParkingFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlatform.set(new FabricClientNetworking());
        MenuScreens.register(ModContent.PAYMENT_MENU, PaymentScreen::new);
        MenuScreens.register(ModContent.WRENCH_MENU, WrenchScreen::new);
        BlockEntityRenderers.register(ModContent.BARRIER_ENTITY, ParkingBarrierRenderer::new);
    }
}
