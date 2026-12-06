package com.ccparking.compat.cc;

import com.ccparking.ModContent;
import com.ccparking.block.ExitStationBlockEntity;
import com.ccparking.block.PaymentStationBlockEntity;
import com.ccparking.block.TicketDispenserBlockEntity;
import com.ccparking.block.TwoTallBlock;
import dan200.computercraft.api.peripheral.PeripheralLookup;
import net.minecraft.block.entity.BlockEntity;

/** Entry point of the CC: Tweaked integration. Only loaded when that mod is installed. */
public final class CCCompat {
    private CCCompat() {
    }

    public static void register() {
        // Registered per block so that both the top and bottom half work.
        PeripheralLookup.get().registerForBlocks((world, pos, state, ignored, side) -> {
            BlockEntity entity = world.getBlockEntity(TwoTallBlock.lowerPos(state, pos));
            if (entity instanceof TicketDispenserBlockEntity dispenser) {
                return new DispenserPeripheral(dispenser);
            }
            if (entity instanceof PaymentStationBlockEntity payment) {
                return new PaymentPeripheral(payment);
            }
            if (entity instanceof ExitStationBlockEntity exit) {
                return new ExitPeripheral(exit);
            }
            return null;
        }, ModContent.TICKET_DISPENSER, ModContent.PAYMENT_STATION, ModContent.EXIT_STATION);

        PeripheralLookup.get().registerForBlockEntity(
                (barrier, side) -> new BarrierPeripheral(barrier), ModContent.BARRIER_ENTITY);
    }
}
