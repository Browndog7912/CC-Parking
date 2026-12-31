package com.ccparking.compat;

import com.ccparking.CCParking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.function.Consumer;

/** The few things the shared code needs that changed between Minecraft versions. This is the 1.21.1 copy. */
public final class Compat {
    private Compat() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CCParking.MOD_ID, path);
    }

    /** A copy of the stack's custom data, or null if it has none. */
    public static CompoundTag itemData(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? null : data.copyTag();
    }

    public static void editItemData(ItemStack stack, Consumer<CompoundTag> edit) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, edit);
    }
}
