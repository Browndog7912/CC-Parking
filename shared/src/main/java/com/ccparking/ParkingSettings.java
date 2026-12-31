package com.ccparking;

import net.minecraft.network.FriendlyByteBuf;

/** What the wrench edits. Stations only use the lot name. Values are always kept in range. */
public record ParkingSettings(String lot, int priceCents, int freeMinutes, int graceMinutes,
                              boolean computerControl) {
    public static final int MAX_LOT_LENGTH = 24;
    public static final int MAX_MINUTES = 10_000;

    public ParkingSettings {
        lot = lot.strip();
        if (lot.length() > MAX_LOT_LENGTH) {
            lot = lot.substring(0, MAX_LOT_LENGTH).strip();
        }
        priceCents = Math.max(0, Math.min(FeeCalculator.MAX_PRICE_CENTS, priceCents));
        freeMinutes = Math.max(0, Math.min(MAX_MINUTES, freeMinutes));
        // At least a minute, otherwise a paid ticket would expire immediately.
        graceMinutes = Math.max(1, Math.min(MAX_MINUTES, graceMinutes));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(lot);
        buf.writeVarInt(priceCents);
        buf.writeVarInt(freeMinutes);
        buf.writeVarInt(graceMinutes);
        buf.writeBoolean(computerControl);
    }

    public static ParkingSettings read(FriendlyByteBuf buf) {
        return new ParkingSettings(buf.readUtf(64), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readBoolean());
    }
}
