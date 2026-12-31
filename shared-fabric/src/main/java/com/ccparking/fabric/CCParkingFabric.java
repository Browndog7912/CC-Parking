package com.ccparking.fabric;

import com.ccparking.CCParking;
import com.ccparking.Platform;
import net.fabricmc.api.ModInitializer;

public class CCParkingFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Platform.set(new FabricPlatform());
        CCParking.init();
        FabricNetworking.registerServer();
        if (CCParking.hasComputerCraft()) {
            // Nothing outside this class and compat.cc refers to CC classes, so the mod runs without it.
            FabricCC.register();
        }
    }
}
