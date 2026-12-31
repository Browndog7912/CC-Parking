package com.ccparking.block;

import com.ccparking.ParkingSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

/** Owner and lot name, shared by the dispenser and both stations. */
public abstract class MachineBlockEntity extends ModBlockEntity {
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
        setChanged();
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
    public boolean mayManage(Player player) {
        return owner == null || owner.equals(player.getUUID()) || player.hasPermissions(2);
    }

    public ParkingSettings settings() {
        return new ParkingSettings(lot, 0, 0, 1, computerControl);
    }

    public void apply(ParkingSettings settings) {
        lot = settings.lot();
        computerControl = settings.computerControl();
        setChanged();
        // The wrench screen reads its starting values from the client's copy of this block entity.
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void writeData(CompoundTag tag) {
        tag.putString("Lot", lot);
        tag.putBoolean("ComputerControl", computerControl);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
    }

    @Override
    protected void readData(CompoundTag tag) {
        lot = tag.getString("Lot");
        computerControl = tag.getBoolean("ComputerControl");
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }
}
