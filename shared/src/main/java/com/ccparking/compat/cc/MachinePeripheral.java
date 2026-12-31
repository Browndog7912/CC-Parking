package com.ccparking.compat.cc;

import com.ccparking.ParkingSettings;
import com.ccparking.block.MachineBlockEntity;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;

/** Methods shared by the dispenser and both stations. */
public abstract class MachinePeripheral extends ParkingPeripheral {
    private final MachineBlockEntity machine;

    protected MachinePeripheral(MachineBlockEntity machine) {
        super(machine, machine.listeners());
        this.machine = machine;
    }

    @LuaFunction(mainThread = true)
    public final String getLotName() {
        return machine.getLot();
    }

    @LuaFunction(mainThread = true)
    public final boolean isControlEnabled() {
        return machine.isComputerControlled();
    }

    @LuaFunction(mainThread = true)
    public final void setLotName(String name) throws LuaException {
        requireControl(machine.isComputerControlled());
        ParkingSettings old = machine.settings();
        machine.apply(new ParkingSettings(name, old.priceCents(), old.freeMinutes(), old.graceMinutes(),
                old.computerControl()));
    }
}
