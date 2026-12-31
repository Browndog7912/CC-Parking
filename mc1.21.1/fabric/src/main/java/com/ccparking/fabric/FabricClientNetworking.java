package com.ccparking.fabric;

import com.ccparking.ClientPlatform;
import com.ccparking.ParkingSettings;
import com.ccparking.net.SaveSettingsPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class FabricClientNetworking implements ClientPlatform {
    @Override
    public void sendSettings(int containerId, ParkingSettings settings) {
        ClientPlayNetworking.send(new SaveSettingsPayload(containerId, settings));
    }
}
