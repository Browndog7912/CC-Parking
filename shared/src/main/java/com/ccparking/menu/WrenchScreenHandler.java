package com.ccparking.menu;

import com.ccparking.ModContent;
import com.ccparking.ParkingSettings;
import com.ccparking.block.MachineBlockEntity;
import com.ccparking.block.TicketDispenserBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;

/**
 * Settings screen opened by the wrench. It has no item slots.
 *
 * <p>The menu tells the client which machine it is about, through synced data values (which
 * travel as 16-bit numbers, so x and z are split in two). The client reads the current
 * settings from its copy of that machine's block entity.
 */
public class WrenchScreenHandler extends AbstractContainerMenu {
    public static final int DATA_SIZE = 7;
    private static final int X_LOW = 0;
    private static final int X_HIGH = 1;
    private static final int Y = 2;
    private static final int Z_LOW = 3;
    private static final int Z_HIGH = 4;
    private static final int DISPENSER = 5;
    private static final int READY = 6;

    private final ContainerLevelAccess access;
    private final ContainerData data;

    public WrenchScreenHandler(int containerId, ContainerLevelAccess access, ContainerData data) {
        super(ModContent.WRENCH_MENU, containerId);
        this.access = access;
        this.data = data;
        addDataSlots(data);
    }

    /** Server side: describes the machine at {@code pos}. */
    public static ContainerData describe(BlockPos pos, boolean dispenser) {
        int[] values = new int[DATA_SIZE];
        values[X_LOW] = pos.getX() & 0xFFFF;
        values[X_HIGH] = (pos.getX() >> 16) & 0xFFFF;
        values[Y] = pos.getY();
        values[Z_LOW] = pos.getZ() & 0xFFFF;
        values[Z_HIGH] = (pos.getZ() >> 16) & 0xFFFF;
        values[DISPENSER] = dispenser ? 1 : 0;
        values[READY] = 1;
        return new ContainerData() {
            @Override
            public int get(int index) {
                return values[index];
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return DATA_SIZE;
            }
        };
    }

    /** False on the client until the server's values have arrived. */
    public boolean isReady() {
        return data.get(READY) == 1;
    }

    public boolean isDispenser() {
        return data.get(DISPENSER) == 1;
    }

    public BlockPos machinePos() {
        int x = (short) data.get(X_HIGH) << 16 | (data.get(X_LOW) & 0xFFFF);
        int z = (short) data.get(Z_HIGH) << 16 | (data.get(Z_LOW) & 0xFFFF);
        return new BlockPos(x, data.get(Y), z);
    }

    /**
     * Called on the server thread with a client's request. It is applied if that player still
     * has this screen open, which the server only opens for someone allowed to manage the machine.
     */
    public static void handleSave(ServerPlayer player, int containerId, ParkingSettings requested) {
        if (player.containerMenu instanceof WrenchScreenHandler screen
                && screen.containerId == containerId) {
            screen.save(player, requested);
        }
    }

    private void save(Player player, ParkingSettings requested) {
        if (!stillValid(player)) {
            return;
        }
        access.execute((level, pos) -> {
            if (level.getBlockEntity(pos) instanceof MachineBlockEntity machine) {
                // Stations ignore the rates, but never let a client change what a dispenser does not own.
                ParkingSettings applied = machine instanceof TicketDispenserBlockEntity
                        ? requested
                        : new ParkingSettings(requested.lot(), 0, 0, 1, requested.computerControl());
                machine.apply(applied);
            }
        });
    }

    @Override
    public boolean stillValid(Player player) {
        return access.evaluate((level, pos) -> level.getBlockEntity(pos) instanceof MachineBlockEntity machine
                && machine.mayManage(player)
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64, true);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }
}
