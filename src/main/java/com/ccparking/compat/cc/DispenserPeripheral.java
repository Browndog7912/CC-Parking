package com.ccparking.compat.cc;

import com.ccparking.FeeCalculator;
import com.ccparking.ParkingSettings;
import com.ccparking.block.TicketDispenserBlockEntity;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;

import java.util.Map;

public class DispenserPeripheral extends MachinePeripheral {
    private final TicketDispenserBlockEntity dispenser;

    public DispenserPeripheral(TicketDispenserBlockEntity dispenser) {
        super(dispenser);
        this.dispenser = dispenser;
    }

    @Override
    public String getType() {
        return "parking_dispenser";
    }

    @LuaFunction(mainThread = true)
    public final Map<String, Object> getRates() {
        ParkingSettings settings = dispenser.settings();
        return Map.of(
                "pricePerMinute", settings.priceCents() / 100.0,
                "freeMinutes", settings.freeMinutes(),
                "minutesToLeave", settings.graceMinutes());
    }

    @LuaFunction(mainThread = true)
    public final int getTicketsIssued() {
        return dispenser.getTicketsIssued();
    }

    @LuaFunction(mainThread = true)
    public final void setPricePerMinute(double price) throws LuaException {
        requireControl(dispenser.isComputerControlled());
        double max = FeeCalculator.MAX_PRICE_CENTS / 100.0;
        // Written this way round so that NaN is rejected too.
        if (!(price >= 0 && price <= max)) {
            throw new LuaException("Price must be between 0 and " + (int) max);
        }
        ParkingSettings old = dispenser.settings();
        dispenser.apply(new ParkingSettings(old.lot(), (int) Math.round(price * 100), old.freeMinutes(),
                old.graceMinutes(), old.computerControl()));
    }

    @LuaFunction(mainThread = true)
    public final void setFreeMinutes(int minutes) throws LuaException {
        requireControl(dispenser.isComputerControlled());
        checkRange(minutes, 0);
        ParkingSettings old = dispenser.settings();
        dispenser.apply(new ParkingSettings(old.lot(), old.priceCents(), minutes, old.graceMinutes(),
                old.computerControl()));
    }

    @LuaFunction(mainThread = true)
    public final void setMinutesToLeave(int minutes) throws LuaException {
        requireControl(dispenser.isComputerControlled());
        checkRange(minutes, 1);
        ParkingSettings old = dispenser.settings();
        dispenser.apply(new ParkingSettings(old.lot(), old.priceCents(), old.freeMinutes(), minutes,
                old.computerControl()));
    }

    private static void checkRange(int minutes, int min) throws LuaException {
        if (minutes < min || minutes > ParkingSettings.MAX_MINUTES) {
            throw new LuaException("Minutes must be between " + min + " and " + ParkingSettings.MAX_MINUTES);
        }
    }
}
