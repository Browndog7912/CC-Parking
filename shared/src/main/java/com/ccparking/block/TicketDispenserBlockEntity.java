package com.ccparking.block;

import com.ccparking.FeeCalculator;
import com.ccparking.ModContent;
import com.ccparking.ParkingConfig;
import com.ccparking.ParkingSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/** The dispenser sets the rates for every ticket it issues. */
public class TicketDispenserBlockEntity extends MachineBlockEntity {
    private int priceCents;
    private int freeMinutes;
    private int graceMinutes;
    private int ticketsIssued;

    public TicketDispenserBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.DISPENSER_ENTITY, pos, state);
        ParkingConfig config = ParkingConfig.get();
        priceCents = (int) Math.round(config.pricePerMinute * 100);
        priceCents = Math.max(0, Math.min(FeeCalculator.MAX_PRICE_CENTS, priceCents));
        freeMinutes = config.freeMinutes;
        graceMinutes = config.exitGraceMinutes;
    }

    public int getTicketsIssued() {
        return ticketsIssued;
    }

    public void countTicket() {
        ticketsIssued++;
        setChanged();
    }

    @Override
    public ParkingSettings settings() {
        return new ParkingSettings(getLot(), priceCents, freeMinutes, graceMinutes,
                isComputerControlled());
    }

    @Override
    public void apply(ParkingSettings settings) {
        priceCents = settings.priceCents();
        freeMinutes = settings.freeMinutes();
        graceMinutes = settings.graceMinutes();
        super.apply(settings);
    }

    @Override
    protected void writeData(CompoundTag tag) {
        super.writeData(tag);
        tag.putInt("PriceCents", priceCents);
        tag.putInt("FreeMinutes", freeMinutes);
        tag.putInt("GraceMinutes", graceMinutes);
        tag.putInt("TicketsIssued", ticketsIssued);
    }

    @Override
    protected void readData(CompoundTag tag) {
        super.readData(tag);
        ticketsIssued = tag.getInt("TicketsIssued");
        if (tag.contains("PriceCents")) {
            priceCents = tag.getInt("PriceCents");
            freeMinutes = tag.getInt("FreeMinutes");
            graceMinutes = tag.getInt("GraceMinutes");
        }
    }
}
