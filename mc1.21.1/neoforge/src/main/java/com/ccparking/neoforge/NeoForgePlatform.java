package com.ccparking.neoforge;

import com.ccparking.Platform;
import com.ccparking.compat.Compat;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Collects everything the shared code registers, then hands it to NeoForge when the matching
 * registry opens (see {@link #onRegister}).
 */
public final class NeoForgePlatform implements Platform {
    private record Entry(ResourceLocation id, Object value) {
    }

    private final Map<ResourceKey<?>, List<Entry>> pending = new LinkedHashMap<>();

    @Override
    public <T> void register(Registry<T> registry, String name, T value) {
        pending.computeIfAbsent(registry.key(), key -> new ArrayList<>()).add(new Entry(Compat.id(name), value));
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void onRegister(RegisterEvent event) {
        List<Entry> entries = pending.get(event.getRegistryKey());
        if (entries == null) {
            return;
        }
        event.register((ResourceKey) event.getRegistryKey(), helper -> {
            RegisterEvent.RegisterHelper raw = (RegisterEvent.RegisterHelper) helper;
            for (Entry entry : entries) {
                raw.register(entry.id(), entry.value());
            }
        });
    }
}
