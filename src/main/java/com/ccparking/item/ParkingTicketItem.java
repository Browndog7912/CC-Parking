package com.ccparking.item;

import com.ccparking.FeeCalculator;
import com.ccparking.ModContent;
import com.ccparking.ParkingConfig;
import com.ccparking.ParkingSettings;
import com.ccparking.block.MachineBlockEntity;
import com.ccparking.block.TicketDispenserBlockEntity;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class ParkingTicketItem extends Item {
    private static final String ISSUED = "Issued";
    private static final String PAID_AT = "PaidAt";
    private static final String SERIAL = "Serial";
    private static final String LOT = "Lot";
    private static final String OWNER = "Owner";
    private static final String PRICE = "PriceCents";
    private static final String FREE = "FreeMinutes";
    private static final String GRACE = "GraceMinutes";

    public enum Status { INVALID, UNPAID, PAID, OVERSTAYED, WRONG_LOT }

    /** What a ticket owes right now. parkedTicks counts from when it was issued. */
    public record Quote(Status status, int fee, long parkedTicks) {
        public boolean canLeave() {
            return status == Status.PAID
                    || ((status == Status.UNPAID || status == Status.OVERSTAYED) && fee == 0);
        }
    }

    public ParkingTicketItem(Settings settings) {
        super(settings);
    }

    public static ItemStack issue(World world, TicketDispenserBlockEntity dispenser) {
        ItemStack stack = new ItemStack(ModContent.PARKING_TICKET);
        NbtCompound nbt = stack.getOrCreateNbt();
        nbt.putLong(ISSUED, world.getTime());
        nbt.putInt(SERIAL, world.getRandom().nextInt(1_000_000));
        // Copied onto the ticket, so later price changes do not affect cars already parked.
        ParkingSettings settings = dispenser.settings();
        nbt.putString(LOT, settings.lot());
        nbt.putInt(PRICE, settings.priceCents());
        nbt.putInt(FREE, settings.freeMinutes());
        nbt.putInt(GRACE, settings.graceMinutes());
        if (dispenser.getOwner() != null) {
            nbt.putUuid(OWNER, dispenser.getOwner());
        }
        return stack;
    }

    /** True when the ticket came from a dispenser with the same lot name and owner. */
    public static boolean matches(ItemStack stack, MachineBlockEntity machine) {
        NbtCompound nbt = stack.getNbt();
        if (nbt == null) {
            return false;
        }
        UUID owner = nbt.containsUuid(OWNER) ? nbt.getUuid(OWNER) : null;
        return Objects.equals(owner, machine.getOwner())
                && nbt.getString(LOT).equalsIgnoreCase(machine.getLot());
    }

    public static String number(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        return String.format("%06d", nbt == null ? 0 : nbt.getInt(SERIAL));
    }

    public static void markPaid(ItemStack stack, World world) {
        stack.getOrCreateNbt().putLong(PAID_AT, world.getTime());
    }

    public static Quote quote(ItemStack stack, World world) {
        NbtCompound nbt = stack.getNbt();
        if (!stack.isOf(ModContent.PARKING_TICKET) || nbt == null || !nbt.contains(ISSUED)) {
            return new Quote(Status.INVALID, 0, 0);
        }
        ParkingConfig config = ParkingConfig.get();
        long now = world.getTime();
        long parked = Math.max(0, now - nbt.getLong(ISSUED));

        if (!nbt.contains(PAID_AT)) {
            int fee = FeeCalculator.fee(parked, nbt.getInt(FREE), nbt.getInt(PRICE), config.maxFee);
            return new Quote(Status.UNPAID, fee, parked);
        }

        long sincePaid = Math.max(0, now - nbt.getLong(PAID_AT));
        if (sincePaid <= nbt.getInt(GRACE) * FeeCalculator.TICKS_PER_MINUTE) {
            return new Quote(Status.PAID, 0, parked);
        }
        // Stayed too long after paying: charge again for the time since payment.
        int fee = FeeCalculator.fee(sincePaid, 0, nbt.getInt(PRICE), config.maxFee);
        return new Quote(Status.OVERSTAYED, fee, parked);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        NbtCompound nbt = stack.getNbt();
        if (nbt == null || !nbt.contains(ISSUED)) {
            tooltip.add(Text.translatable("tooltip.ccparking.blank").formatted(Formatting.GRAY));
            return;
        }
        tooltip.add(Text.translatable("tooltip.ccparking.serial",
                String.format("%06d", nbt.getInt(SERIAL))).formatted(Formatting.GRAY));
        if (!nbt.getString(LOT).isEmpty()) {
            tooltip.add(Text.translatable("tooltip.ccparking.lot", nbt.getString(LOT)).formatted(Formatting.GRAY));
        }
        boolean paid = nbt.contains(PAID_AT);
        tooltip.add(Text.translatable(paid ? "tooltip.ccparking.paid" : "tooltip.ccparking.unpaid")
                .formatted(paid ? Formatting.GREEN : Formatting.RED));
    }
}
