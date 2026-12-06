package com.ccparking.block;

import com.ccparking.FeeCalculator;
import com.ccparking.ModContent;
import com.ccparking.ParkingConfig;
import com.ccparking.ParkingSettings;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;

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
        markDirty();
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
    protected void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putInt("PriceCents", priceCents);
        nbt.putInt("FreeMinutes", freeMinutes);
        nbt.putInt("GraceMinutes", graceMinutes);
        nbt.putInt("TicketsIssued", ticketsIssued);
    }

    @Override
    public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        ticketsIssued = nbt.getInt("TicketsIssued");
        if (nbt.contains("PriceCents")) {
            priceCents = nbt.getInt("PriceCents");
            freeMinutes = nbt.getInt("FreeMinutes");
            graceMinutes = nbt.getInt("GraceMinutes");
        }
    }
}
