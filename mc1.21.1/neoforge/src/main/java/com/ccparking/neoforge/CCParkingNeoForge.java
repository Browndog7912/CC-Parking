package com.ccparking.neoforge;

import com.ccparking.CCParking;
import com.ccparking.Platform;
import com.ccparking.menu.WrenchScreenHandler;
import com.ccparking.net.SaveSettingsPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@Mod(CCParking.MOD_ID)
public class CCParkingNeoForge {
    public CCParkingNeoForge(IEventBus modBus) {
        NeoForgePlatform platform = new NeoForgePlatform();
        Platform.set(platform);
        CCParking.init();

        modBus.addListener(platform::onRegister);
        modBus.addListener(CCParkingNeoForge::registerPayloads);
        if (CCParking.hasComputerCraft()) {
            // Nothing outside this class and compat.cc refers to CC classes, so the mod runs without it.
            modBus.addListener(NeoForgeCC::registerCapabilities);
        }
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        // Handlers run on the server thread.
        registrar.playToServer(SaveSettingsPayload.TYPE, SaveSettingsPayload.CODEC, (payload, context) ->
                WrenchScreenHandler.handleSave((ServerPlayer) context.player(), payload.containerId(),
                        payload.settings()));
    }
}
