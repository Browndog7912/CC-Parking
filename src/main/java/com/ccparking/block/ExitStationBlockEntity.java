package com.ccparking.block;

import com.ccparking.ModContent;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;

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
        markDirty();
    }

    @Override
    protected void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putInt("CarsExited", carsExited);
    }

    @Override
    public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        carsExited = nbt.getInt("CarsExited");
    }
}
