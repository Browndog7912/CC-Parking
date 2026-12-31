package com.ccparking.fabric;

import com.ccparking.Platform;
import com.ccparking.compat.Compat;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;

import java.nio.file.Path;

public final class FabricPlatform implements Platform {
    @Override
    public <T> void register(Registry<T> registry, String name, T value) {
        Registry.register(registry, Compat.id(name), value);
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }
}
