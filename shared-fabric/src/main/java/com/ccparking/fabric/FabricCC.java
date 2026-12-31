package com.ccparking.fabric;

import com.ccparking.ModContent;
import com.ccparking.compat.cc.CCCompat;
import dan200.computercraft.api.peripheral.PeripheralLookup;

/** Registers the peripherals with CC: Tweaked on Fabric. Only loaded when that mod is installed. */
final class FabricCC {
    private FabricCC() {
    }

    static void register() {
        // Registered per block so that both the top and bottom half work.
        PeripheralLookup.get().registerForBlocks(
                (level, pos, state, entity, side) -> CCCompat.forMachine(level, pos, state),
                ModContent.TICKET_DISPENSER, ModContent.PAYMENT_STATION, ModContent.EXIT_STATION);

        PeripheralLookup.get().registerForBlockEntity(
                (barrier, side) -> CCCompat.forBarrier(barrier), ModContent.BARRIER_ENTITY);
    }
}
