package com.ccparking.compat.cc;

import com.ccparking.block.EventListeners;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import net.minecraft.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/** Shared parts of every parking peripheral: events and identity. */
public abstract class ParkingPeripheral implements IPeripheral {
    private final BlockEntity target;
    private final EventListeners listeners;

    protected ParkingPeripheral(BlockEntity target, EventListeners listeners) {
        this.target = target;
        this.listeners = listeners;
    }

    protected static void requireControl(boolean allowed) throws LuaException {
        if (!allowed) {
            throw new LuaException("Computer control is off. The owner can turn it on with a Parking Wrench.");
        }
    }

    @Override
    public void attach(IComputerAccess computer) {
        listeners.add(computer, (event, args) -> {
            // As with other peripherals, the first event argument is the peripheral's name.
            Object[] withName = new Object[args.length + 1];
            withName[0] = computer.getAttachmentName();
            System.arraycopy(args, 0, withName, 1, args.length);
            computer.queueEvent(event, withName);
        });
    }

    @Override
    public void detach(IComputerAccess computer) {
        listeners.remove(computer);
    }

    @Override
    public Object getTarget() {
        return target;
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        return other instanceof ParkingPeripheral peripheral && peripheral.target == target;
    }
}
