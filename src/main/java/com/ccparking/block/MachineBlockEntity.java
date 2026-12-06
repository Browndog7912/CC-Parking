package com.ccparking.block;

import com.ccparking.ParkingSettings;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;

import java.util.UUID;

/** Owner and lot name, shared by the dispenser and both stations. */
public abstract class MachineBlockEntity extends BlockEntity {
    private UUID owner;
    private String lot = "";
    private boolean computerControl;
    private final EventListeners listeners = new EventListeners();

    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public UUID getOwner() {
        return owner;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        markDirty();
    }

    public String getLot() {
        return lot;
    }

    /** Whether computers may change things, not just read them. Off until the owner allows it. */
    public boolean isComputerControlled() {
        return computerControl;
    }

    public EventListeners listeners() {
        return listeners;
    }

    /** The owner and operators. A machine nobody owns (placed by command) is open to all. */
    public boolean mayManage(PlayerEntity player) {
        return owner == null || owner.equals(player.getUuid()) || player.hasPermissionLevel(2);
    }

    public ParkingSettings settings() {
        return new ParkingSettings(lot, 0, 0, 1, computerControl);
    }

    public void apply(ParkingSettings settings) {
        lot = settings.lot();
        computerControl = settings.computerControl();
        markDirty();
    }

    @Override
    protected void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putString("Lot", lot);
        nbt.putBoolean("ComputerControl", computerControl);
        if (owner != null) {
            nbt.putUuid("Owner", owner);
        }
    }

    @Override
    public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        lot = nbt.getString("Lot");
        computerControl = nbt.getBoolean("ComputerControl");
        owner = nbt.containsUuid("Owner") ? nbt.getUuid("Owner") : null;
    }
}
