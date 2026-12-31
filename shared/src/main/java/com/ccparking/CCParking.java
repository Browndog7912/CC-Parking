package com.ccparking;

public final class CCParking {
    public static final String MOD_ID = "ccparking";
    public static final String CC_MOD_ID = "computercraft";

    private CCParking() {
    }

    public static boolean hasComputerCraft() {
        return Platform.get().isModLoaded(CC_MOD_ID);
    }

    /** Called by each loader once its {@link Platform} is installed. */
    public static void init() {
        ParkingConfig.load();
        ModContent.register(Platform.get());
    }
}
