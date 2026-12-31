package com.ccparking.neoforge;

import com.ccparking.CCParking;
import com.ccparking.ClientPlatform;
import com.ccparking.ModContent;
import com.ccparking.ParkingSettings;
import com.ccparking.client.ParkingBarrierRenderer;
import com.ccparking.client.PaymentScreen;
import com.ccparking.client.WrenchScreen;
import com.ccparking.net.SaveSettingsPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The client half of the mod; NeoForge only creates it on the client. */
@Mod(value = CCParking.MOD_ID, dist = Dist.CLIENT)
public class CCParkingNeoForgeClient {
    public CCParkingNeoForgeClient(IEventBus modBus) {
        ClientPlatform.set(new ClientPlatform() {
            @Override
            public void sendSettings(int containerId, ParkingSettings settings) {
                PacketDistributor.sendToServer(new SaveSettingsPayload(containerId, settings));
            }
        });
        modBus.addListener(CCParkingNeoForgeClient::registerScreens);
        modBus.addListener(CCParkingNeoForgeClient::registerRenderers);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModContent.PAYMENT_MENU, PaymentScreen::new);
        event.register(ModContent.WRENCH_MENU, WrenchScreen::new);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModContent.BARRIER_ENTITY, ParkingBarrierRenderer::new);
    }
}
