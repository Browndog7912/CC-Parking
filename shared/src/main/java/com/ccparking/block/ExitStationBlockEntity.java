package com.ccparking.block;

import com.ccparking.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

public class ExitStationBlockEntity extends MachineBlockEntity {
    private int carsExited;

    public ExitStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.EXIT_ENTITY, pos, state);
    }

    public int getCarsExited() {
        return carsExited;
    }

    public void countExit() {
        carsExited++;
        setChanged();
    }

    @Override
    protected void writeData(CompoundTag tag) {
        super.writeData(tag);
        tag.putInt("CarsExited", carsExited);
    }

    @Override
    protected void readData(CompoundTag tag) {
        super.readData(tag);
        carsExited = tag.getInt("CarsExited");
    }
}
