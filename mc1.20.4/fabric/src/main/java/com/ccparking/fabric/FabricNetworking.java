package com.ccparking.fabric;

import com.ccparking.ParkingSettings;
import com.ccparking.compat.Compat;
import com.ccparking.menu.WrenchScreenHandler;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.ResourceLocation;

/** The wrench's one packet, in the 1.20.x style: an id and a raw buffer. */
public final class FabricNetworking {
    public static final ResourceLocation SAVE_PACKET = Compat.id("save_settings");

    private FabricNetworking() {
    }

    public static void registerServer() {
        ServerPlayNetworking.registerGlobalReceiver(SAVE_PACKET, (server, player, handler, buf, sender) -> {
            // Read here on the network thread, applied on the server thread.
            int containerId = buf.readVarInt();
            ParkingSettings requested = ParkingSettings.read(buf);
            server.execute(() -> WrenchScreenHandler.handleSave(player, containerId, requested));
        });
    }
}
