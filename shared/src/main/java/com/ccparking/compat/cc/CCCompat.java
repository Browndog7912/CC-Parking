package com.ccparking.compat.cc;

import com.ccparking.block.ExitStationBlockEntity;
import com.ccparking.block.ParkingBarrierBlockEntity;
import com.ccparking.block.PaymentStationBlockEntity;
import com.ccparking.block.TicketDispenserBlockEntity;
import com.ccparking.block.TwoTallBlock;
import dan200.computercraft.api.peripheral.IPeripheral;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The peripherals themselves, whatever the loader. Each loader module registers them with
 * CC: Tweaked in its own way. Only loaded when that mod is installed.
 */
public final class CCCompat {
    private CCCompat() {
    }

    /** For the dispenser and the stations, whose block entity sits in the bottom half. */
    public static IPeripheral forMachine(Level level, BlockPos pos, BlockState state) {
        BlockEntity entity = level.getBlockEntity(TwoTallBlock.lowerPos(state, pos));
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
    }

    public static IPeripheral forBarrier(ParkingBarrierBlockEntity barrier) {
        return new BarrierPeripheral(barrier);
    }
}
