package com.ccparking;

/** Client-only loader hooks. Kept apart from {@link Platform} so dedicated servers never touch it. */
public interface ClientPlatform {
    /** Asks the server to apply new wrench settings to the machine of the open wrench screen. */
    void sendSettings(int containerId, ParkingSettings settings);

    static ClientPlatform get() {
        return Holder.instance;
    }

    static void set(ClientPlatform platform) {
        Holder.instance = platform;
    }

    final class Holder {
        private static ClientPlatform instance;

        private Holder() {
        }
    }
}
