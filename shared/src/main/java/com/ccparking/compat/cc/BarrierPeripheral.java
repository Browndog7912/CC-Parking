package com.ccparking.compat.cc;

import com.ccparking.block.ParkingBarrierBlock;
import com.ccparking.block.ParkingBarrierBlockEntity;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;

public class BarrierPeripheral extends ParkingPeripheral {
    private final ParkingBarrierBlockEntity barrier;

    public BarrierPeripheral(ParkingBarrierBlockEntity barrier) {
        super(barrier, barrier.listeners());
        this.barrier = barrier;
    }

    @Override
    public String getType() {
        return "parking_barrier";
    }

    @LuaFunction(mainThread = true)
    public final boolean isOpen() {
        return ParkingBarrierBlock.isOpen(barrier.getLevel(), barrier.getBlockPos());
    }

    @LuaFunction(mainThread = true)
    public final boolean isHeldOpen() {
        return barrier.isHeldOpen();
    }

    @LuaFunction(mainThread = true)
    public final int getArmLength() {
        return barrier.getLength();
    }

    @LuaFunction(mainThread = true)
    public final boolean isControlEnabled() {
        return barrier.isComputerControlled();
    }

    /** Opens once, closing by itself like a ticketed entry. */
    @LuaFunction(mainThread = true)
    public final void open() throws LuaException {
        requireControl(barrier.isComputerControlled());
        ParkingBarrierBlock.open(barrier.getLevel(), barrier.getBlockPos());
    }

    @LuaFunction(mainThread = true)
    public final boolean close() throws LuaException {
        requireControl(barrier.isComputerControlled());
        return barrier.tryClose();
    }

    @LuaFunction(mainThread = true)
    public final void setHeldOpen(boolean held) throws LuaException {
        requireControl(barrier.isComputerControlled());
        if (held) {
            barrier.holdOpen();
        } else {
            barrier.release();
        }
    }
}
