package com.ccparking.compat.cc;

import com.ccparking.block.ExitStationBlockEntity;
import dan200.computercraft.api.lua.LuaFunction;

public class ExitPeripheral extends MachinePeripheral {
    private final ExitStationBlockEntity exit;

    public ExitPeripheral(ExitStationBlockEntity exit) {
        super(exit);
        this.exit = exit;
    }

    @Override
    public String getType() {
        return "parking_exit";
    }

    @LuaFunction(mainThread = true)
    public final int getCarsExited() {
        return exit.getCarsExited();
    }
}
