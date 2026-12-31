package com.ccparking.neoforge;

import com.ccparking.ModContent;
import com.ccparking.compat.cc.CCCompat;
import dan200.computercraft.api.peripheral.PeripheralCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Registers the peripherals with CC: Tweaked on NeoForge. Only loaded when that mod is installed. */
final class NeoForgeCC {
    private NeoForgeCC() {
    }

    static void registerCapabilities(RegisterCapabilitiesEvent event) {
        // Registered per block so that both the top and bottom half work.
        event.registerBlock(PeripheralCapability.get(),
                (level, pos, state, entity, side) -> CCCompat.forMachine(level, pos, state),
                ModContent.TICKET_DISPENSER, ModContent.PAYMENT_STATION, ModContent.EXIT_STATION);

        event.registerBlockEntity(PeripheralCapability.get(), ModContent.BARRIER_ENTITY,
                (barrier, side) -> CCCompat.forBarrier(barrier));
    }
}
