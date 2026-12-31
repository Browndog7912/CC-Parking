package com.ccparking;

import net.minecraft.core.Registry;

import java.nio.file.Path;

/**
 * What the shared code needs from the mod loader. Each loader module provides one
 * implementation and installs it with {@link #set} before anything else runs.
 */
public interface Platform {
    <T> void register(Registry<T> registry, String name, T value);

    boolean isModLoaded(String modId);

    Path configDir();

    static Platform get() {
        if (Holder.instance == null) {
            throw new IllegalStateException("CC: Parking platform was not initialised");
        }
        return Holder.instance;
    }

    static void set(Platform platform) {
        Holder.instance = platform;
    }

    final class Holder {
        private static Platform instance;

        private Holder() {
        }
    }
}
