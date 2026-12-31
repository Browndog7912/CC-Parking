package com.ccparking.compat;

import com.ccparking.CCParking;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

/** The few things the shared code needs that changed between Minecraft versions. This is the 1.20.x copy. */
public final class Compat {
    private Compat() {
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(CCParking.MOD_ID, path);
    }

    /** The stack's custom data, or null if it has none. Read only. */
    public static CompoundTag itemData(ItemStack stack) {
        return stack.getTag();
    }

    public static void editItemData(ItemStack stack, Consumer<CompoundTag> edit) {
        edit.accept(stack.getOrCreateTag());
    }
}
