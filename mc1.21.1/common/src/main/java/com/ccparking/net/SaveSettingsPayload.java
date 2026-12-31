package com.ccparking.net;

import com.ccparking.ParkingSettings;
import com.ccparking.compat.Compat;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Wrench screen to server: the new settings for the machine the screen is open on. */
public record SaveSettingsPayload(int containerId, ParkingSettings settings) implements CustomPacketPayload {
    public static final Type<SaveSettingsPayload> TYPE = new Type<>(Compat.id("save_settings"));

    public static final StreamCodec<FriendlyByteBuf, SaveSettingsPayload> CODEC = new StreamCodec<>() {
        @Override
        public SaveSettingsPayload decode(FriendlyByteBuf buf) {
            return new SaveSettingsPayload(buf.readVarInt(), ParkingSettings.read(buf));
        }

        @Override
        public void encode(FriendlyByteBuf buf, SaveSettingsPayload payload) {
            buf.writeVarInt(payload.containerId());
            payload.settings().write(buf);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
