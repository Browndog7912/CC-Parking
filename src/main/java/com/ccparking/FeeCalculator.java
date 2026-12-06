package com.ccparking;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Plain arithmetic with no Minecraft types, so it can be tested on its own. */
public final class FeeCalculator {
    public static final long TICKS_PER_MINUTE = 20L * 60L;
    /** Prices are whole hundredths of an emerald; 20 means 0.2 emeralds per minute. */
    public static final int MAX_PRICE_CENTS = 6400;

    private FeeCalculator() {
    }

    /**
     * Fee in emeralds for a stay. Every started minute is charged once the free time is
     * over, and the total is rounded up to whole emeralds and limited to 0..64.
     */
    public static int fee(long elapsedTicks, int freeMinutes, int priceCents, int maxFee) {
        long elapsed = Math.max(0L, elapsedTicks);
        if (freeMinutes > 0 && elapsed <= freeMinutes * TICKS_PER_MINUTE) {
            return 0;
        }
        long minutes = Math.max(1L, (elapsed + TICKS_PER_MINUTE - 1) / TICKS_PER_MINUTE);
        long total = (minutes * Math.max(0, priceCents) + 99) / 100;
        long cap = Math.max(0, Math.min(64, maxFee));
        return (int) Math.min(total, cap);
    }

    /** Turns "0.25" into 25. Returns the fallback if the text is not a price. */
    public static int parsePrice(String text, int fallback) {
        try {
            BigDecimal cents = new BigDecimal(text.trim()).movePointRight(2).setScale(0, RoundingMode.HALF_UP);
            return Math.max(0, Math.min(MAX_PRICE_CENTS, cents.intValueExact()));
        } catch (NumberFormatException | ArithmeticException e) {
            return fallback;
        }
    }

    public static String formatPrice(int cents) {
        return BigDecimal.valueOf(cents, 2).stripTrailingZeros().toPlainString();
    }
}
