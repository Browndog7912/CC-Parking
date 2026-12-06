package com.ccparking;

import com.ccparking.compat.cc.CCCompat;
import com.ccparking.screen.WrenchScreenHandler;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Identifier;

public class CCParking implements ModInitializer {
    public static final String MOD_ID = "ccparking";

    public static Identifier id(String path) {
        return new Identifier(MOD_ID, path);
    }

    public static boolean hasComputerCraft() {
        return FabricLoader.getInstance().isModLoaded("computercraft");
    }

    @Override
    public void onInitialize() {
        ParkingConfig.load();
        ModContent.register();
        WrenchScreenHandler.registerNetworking();
        if (hasComputerCraft()) {
            // Nothing outside compat.cc refers to CC classes, so the mod runs without it.
            CCCompat.register();
        }
    }
}
