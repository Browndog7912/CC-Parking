package com.ccparking.item;

import com.ccparking.FeeCalculator;
import com.ccparking.ModContent;
import com.ccparking.ParkingConfig;
import com.ccparking.ParkingSettings;
import com.ccparking.block.MachineBlockEntity;
import com.ccparking.block.TicketDispenserBlockEntity;
import com.ccparking.compat.Compat;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Ticket logic that does not depend on the Minecraft version. The item itself is in each version's own source. */
public final class Tickets {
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

    private Tickets() {
    }

    public static ItemStack issue(Level level, TicketDispenserBlockEntity dispenser) {
        ItemStack stack = new ItemStack(ModContent.PARKING_TICKET);
        // Copied onto the ticket, so later price changes do not affect cars already parked.
        ParkingSettings settings = dispenser.settings();
        long now = level.getGameTime();
        int serial = level.getRandom().nextInt(1_000_000);
        UUID owner = dispenser.getOwner();
        Compat.editItemData(stack, tag -> {
            tag.putLong(ISSUED, now);
            tag.putInt(SERIAL, serial);
            tag.putString(LOT, settings.lot());
            tag.putInt(PRICE, settings.priceCents());
            tag.putInt(FREE, settings.freeMinutes());
            tag.putInt(GRACE, settings.graceMinutes());
            if (owner != null) {
                tag.putUUID(OWNER, owner);
            }
        });
        return stack;
    }

    /** True when the ticket came from a dispenser with the same lot name and owner. */
    public static boolean matches(ItemStack stack, MachineBlockEntity machine) {
        CompoundTag tag = Compat.itemData(stack);
        if (tag == null) {
            return false;
        }
        UUID owner = tag.hasUUID(OWNER) ? tag.getUUID(OWNER) : null;
        return Objects.equals(owner, machine.getOwner())
                && tag.getString(LOT).equalsIgnoreCase(machine.getLot());
    }

    public static String number(ItemStack stack) {
        CompoundTag tag = Compat.itemData(stack);
        return String.format("%06d", tag == null ? 0 : tag.getInt(SERIAL));
    }

    public static void markPaid(ItemStack stack, Level level) {
        long now = level.getGameTime();
        Compat.editItemData(stack, tag -> tag.putLong(PAID_AT, now));
    }

    public static Quote quote(ItemStack stack, Level level) {
        CompoundTag tag = Compat.itemData(stack);
        if (!stack.is(ModContent.PARKING_TICKET) || tag == null || !tag.contains(ISSUED)) {
            return new Quote(Status.INVALID, 0, 0);
        }
        ParkingConfig config = ParkingConfig.get();
        long now = level.getGameTime();
        long parked = Math.max(0, now - tag.getLong(ISSUED));

        if (!tag.contains(PAID_AT)) {
            int fee = FeeCalculator.fee(parked, tag.getInt(FREE), tag.getInt(PRICE), config.maxFee);
            return new Quote(Status.UNPAID, fee, parked);
        }

        long sincePaid = Math.max(0, now - tag.getLong(PAID_AT));
        if (sincePaid <= tag.getInt(GRACE) * FeeCalculator.TICKS_PER_MINUTE) {
            return new Quote(Status.PAID, 0, parked);
        }
        // Stayed too long after paying: charge again for the time since payment.
        int fee = FeeCalculator.fee(sincePaid, 0, tag.getInt(PRICE), config.maxFee);
        return new Quote(Status.OVERSTAYED, fee, parked);
    }

    public static List<Component> tooltip(ItemStack stack) {
        List<Component> lines = new ArrayList<>();
        CompoundTag tag = Compat.itemData(stack);
        if (tag == null || !tag.contains(ISSUED)) {
            lines.add(Component.translatable("tooltip.ccparking.blank").withStyle(ChatFormatting.GRAY));
            return lines;
        }
        lines.add(Component.translatable("tooltip.ccparking.serial",
                String.format("%06d", tag.getInt(SERIAL))).withStyle(ChatFormatting.GRAY));
        if (!tag.getString(LOT).isEmpty()) {
            lines.add(Component.translatable("tooltip.ccparking.lot", tag.getString(LOT))
                    .withStyle(ChatFormatting.GRAY));
        }
        boolean paid = tag.contains(PAID_AT);
        lines.add(Component.translatable(paid ? "tooltip.ccparking.paid" : "tooltip.ccparking.unpaid")
                .withStyle(paid ? ChatFormatting.GREEN : ChatFormatting.RED));
        return lines;
    }
}
