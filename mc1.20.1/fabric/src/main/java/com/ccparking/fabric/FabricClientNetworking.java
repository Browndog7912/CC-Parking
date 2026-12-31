package com.ccparking.fabric;

import com.ccparking.ClientPlatform;
import com.ccparking.ParkingSettings;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.FriendlyByteBuf;

public final class FabricClientNetworking implements ClientPlatform {
    @Override
    public void sendSettings(int containerId, ParkingSettings settings) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(containerId);
        settings.write(buf);
        ClientPlayNetworking.send(FabricNetworking.SAVE_PACKET, buf);
    }
}
