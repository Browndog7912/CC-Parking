package com.ccparking.fabric;

import com.ccparking.menu.WrenchScreenHandler;
import com.ccparking.net.SaveSettingsPayload;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/** The wrench's one packet, in the 1.21 style: a typed payload. */
public final class FabricNetworking {
    private FabricNetworking() {
    }

    public static void registerServer() {
        PayloadTypeRegistry.playC2S().register(SaveSettingsPayload.TYPE, SaveSettingsPayload.CODEC);
        // Handlers run on the server thread.
        ServerPlayNetworking.registerGlobalReceiver(SaveSettingsPayload.TYPE, (payload, context) ->
                WrenchScreenHandler.handleSave(context.player(), payload.containerId(), payload.settings()));
    }
}
