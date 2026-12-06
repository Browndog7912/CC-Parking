package com.ccparking.screen;

import com.ccparking.CCParking;
import com.ccparking.ModContent;
import com.ccparking.ParkingSettings;
import com.ccparking.block.MachineBlockEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.util.Identifier;

/** Settings screen opened by the wrench. It has no item slots. */
public class WrenchScreenHandler extends ScreenHandler {
    public static final Identifier SAVE_PACKET = CCParking.id("save_settings");

    private final boolean dispenser;
    private final ParkingSettings settings;
    private final ScreenHandlerContext context;

    public WrenchScreenHandler(int syncId, boolean dispenser, ParkingSettings settings,
                               ScreenHandlerContext context) {
        super(ModContent.WRENCH_SCREEN_HANDLER, syncId);
        this.dispenser = dispenser;
        this.settings = settings;
        this.context = context;
    }

    public boolean isDispenser() {
        return dispenser;
    }

    public ParkingSettings getSettings() {
        return settings;
    }

    /**
     * The client only sends a request. It is applied if that player still has this screen
     * open, which the server only opens for someone allowed to manage the machine.
     */
    public static void registerNetworking() {
        ServerPlayNetworking.registerGlobalReceiver(SAVE_PACKET, (server, player, networkHandler, buf, sender) -> {
            int syncId = buf.readVarInt();
            ParkingSettings requested = ParkingSettings.read(buf);
            server.execute(() -> {
                if (player.currentScreenHandler instanceof WrenchScreenHandler screen
                        && screen.syncId == syncId) {
                    screen.save(player, requested);
                }
            });
        });
    }

    private void save(PlayerEntity player, ParkingSettings requested) {
        if (!canUse(player)) {
            return;
        }
        context.run((world, pos) -> {
            if (world.getBlockEntity(pos) instanceof MachineBlockEntity machine) {
                machine.apply(requested);
            }
        });
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return context.get((world, pos) -> world.getBlockEntity(pos) instanceof MachineBlockEntity machine
                && machine.mayManage(player)
                && player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64, true);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slot) {
        return ItemStack.EMPTY;
    }
}
