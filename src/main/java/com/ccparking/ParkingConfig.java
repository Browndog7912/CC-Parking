package com.ccparking;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Stored in config/ccparking.json. These are the starting values for a newly placed ticket
 * dispenser (change them in game with the wrench), plus the fee limit for every lot.
 * Minutes are real minutes at 20 ticks per second.
 */
public class ParkingConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger(CCParking.MOD_ID);
    private static ParkingConfig instance = new ParkingConfig();

    public double pricePerMinute = 0.2;
    public int maxFee = 16;
    public int freeMinutes = 0;
    public int exitGraceMinutes = 3;

    public static ParkingConfig get() {
        return instance;
    }

    public static void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("ccparking.json");
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        try {
            if (Files.exists(file)) {
                ParkingConfig loaded = gson.fromJson(Files.readString(file), ParkingConfig.class);
                if (loaded != null) {
                    instance = loaded;
                }
            } else {
                Files.writeString(file, gson.toJson(instance));
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Could not read {}, using default prices", file, e);
        }
    }
}
