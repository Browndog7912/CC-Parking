package com.ccparking.compat.cc;

import com.ccparking.block.PaymentStationBlockEntity;
import dan200.computercraft.api.lua.LuaFunction;

public class PaymentPeripheral extends MachinePeripheral {
    private final PaymentStationBlockEntity station;

    public PaymentPeripheral(PaymentStationBlockEntity station) {
        super(station);
        this.station = station;
    }

    @Override
    public String getType() {
        return "parking_payment";
    }

    @LuaFunction(mainThread = true)
    public final int getStoredEmeralds() {
        return station.getStoredEmeralds();
    }

    @LuaFunction(mainThread = true)
    public final int getTotalEarned() {
        return station.getTotalEarned();
    }

    @LuaFunction(mainThread = true)
    public final int getPaymentCount() {
        return station.getPaymentCount();
    }
}
