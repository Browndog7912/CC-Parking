package com.ccparking.block;

import com.ccparking.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.UUID;

public class ParkingBarrierBlockEntity extends ModBlockEntity {
    public static final int MAX_LENGTH = 5;
    private static final int DEFAULT_LENGTH = 3;
    private static final int CLOSE_AFTER_PASSING = 20;   // 1 second
    private static final int CLOSE_IF_UNUSED = 300;      // 15 seconds
    private static final float ARM_SPEED = 0.1f;         // fully up or down in 10 ticks

    private int wantedLength = DEFAULT_LENGTH;
    private int length = 0;
    private UUID owner;
    private boolean computerControl;
    private boolean heldByComputer;
    private final EventListeners listeners = new EventListeners();

    // Server side, while open.
    private int openTicks;
    private int clearTicks;
    private boolean someonePassed;
    private boolean heldByRedstone;

    // Client side, for the animation.
    private float progress = -1;
    private float previousProgress;

    public ParkingBarrierBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.BARRIER_ENTITY, pos, state);
    }

    public int getLength() {
        return length;
    }

    public float getProgress(float partialTick) {
        return progress < 0 ? 0 : Mth.lerp(partialTick, previousProgress, progress);
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        setChanged();
    }

    public boolean mayManage(Player player) {
        return owner == null || owner.equals(player.getUUID()) || player.hasPermissions(2);
    }

    public boolean isComputerControlled() {
        return computerControl;
    }

    /** Wrench action. Returns the new setting. */
    public boolean toggleComputerControl(Player player) {
        if (owner == null) {
            owner = player.getUUID();
        }
        computerControl = !computerControl;
        if (!computerControl) {
            release();
        }
        setChanged();
        return computerControl;
    }

    public EventListeners listeners() {
        return listeners;
    }

    public boolean isHeldOpen() {
        return heldByComputer;
    }

    public void holdOpen() {
        heldByComputer = true;
        setChanged();
        ParkingBarrierBlock.open(level, worldPosition);
    }

    /** Ends a hold; the arm then comes down as soon as the lane is clear. */
    public void release() {
        if (heldByComputer) {
            heldByComputer = false;
            heldByRedstone = true;
            setChanged();
        }
    }

    /** Lowers the arm now. False if something is in the way or redstone is holding it up. */
    public boolean tryClose() {
        BlockState state = getBlockState();
        if (!state.is(ModContent.PARKING_BARRIER) || level.hasNeighborSignal(worldPosition)
                || isLaneOccupied(level, worldPosition, state.getValue(ParkingBarrierBlock.FACING))) {
            return false;
        }
        heldByComputer = false;
        setChanged();
        ParkingBarrierBlock.setOpen(level, worldPosition, false);
        return true;
    }

    private static Direction armDirection(Direction facing) {
        return facing.getClockWise();
    }

    /** Places arm blocks until the wanted length or the first obstacle. */
    void rebuildArm(Level level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(ParkingBarrierBlock.FACING);
        removeArm(level, pos, facing);
        int placed = 0;
        for (int i = 1; i <= wantedLength; i++) {
            BlockPos target = pos.relative(armDirection(facing), i);
            if (!level.getBlockState(target).canBeReplaced()) {
                break;
            }
            level.setBlock(target, ModContent.PARKING_BARRIER_ARM.defaultBlockState()
                    .setValue(ParkingBarrierArmBlock.FACING, facing)
                    .setValue(ParkingBarrierArmBlock.OFFSET, i)
                    .setValue(ParkingBarrierArmBlock.OPEN, state.getValue(ParkingBarrierBlock.OPEN)),
                    Block.UPDATE_ALL);
            placed = i;
        }
        length = placed;
        setChanged();
        level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
    }

    static void removeArm(Level level, BlockPos pos, Direction facing) {
        for (int i = 1; i <= MAX_LENGTH; i++) {
            BlockPos target = pos.relative(armDirection(facing), i);
            if (isOwnArm(level.getBlockState(target), facing, i)) {
                level.setBlock(target, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    private static boolean isOwnArm(BlockState state, Direction facing, int offset) {
        return state.is(ModContent.PARKING_BARRIER_ARM)
                && state.getValue(ParkingBarrierArmBlock.FACING) == facing
                && state.getValue(ParkingBarrierArmBlock.OFFSET) == offset;
    }

    int cycleLength(Level level, BlockPos pos, BlockState state) {
        wantedLength = wantedLength % MAX_LENGTH + 1;
        rebuildArm(level, pos, state);
        return length;
    }

    void onOpenChanged(Level level, BlockPos pos, Direction facing, boolean open) {
        openTicks = 0;
        clearTicks = 0;
        someonePassed = false;
        heldByRedstone = false;
        for (int i = 1; i <= length; i++) {
            BlockPos target = pos.relative(armDirection(facing), i);
            BlockState arm = level.getBlockState(target);
            if (isOwnArm(arm, facing, i)) {
                level.setBlock(target, arm.setValue(ParkingBarrierArmBlock.OPEN, open), Block.UPDATE_ALL);
            }
        }
    }

    public void tick(Level level, BlockPos pos, BlockState state) {
        boolean open = state.getValue(ParkingBarrierBlock.OPEN);
        if (level.isClientSide) {
            float target = open ? 1 : 0;
            if (progress < 0) {
                progress = target; // no animation when the chunk first loads
            }
            previousProgress = progress;
            progress = progress < target
                    ? Math.min(target, progress + ARM_SPEED)
                    : Math.max(target, progress - ARM_SPEED);
            return;
        }
        if (!open) {
            return;
        }
        if (heldByComputer) {
            return;
        }
        if (level.hasNeighborSignal(pos)) {
            heldByRedstone = true;
            return;
        }
        if (isLaneOccupied(level, pos, state.getValue(ParkingBarrierBlock.FACING))) {
            // Never lower the arm onto someone.
            someonePassed = true;
            clearTicks = 0;
            return;
        }
        openTicks++;
        if (heldByRedstone
                || (someonePassed && ++clearTicks >= CLOSE_AFTER_PASSING)
                || openTicks >= CLOSE_IF_UNUSED) {
            ParkingBarrierBlock.setOpen(level, pos, false);
        }
    }

    private boolean isLaneOccupied(Level level, BlockPos pos, Direction facing) {
        if (length == 0) {
            return false;
        }
        Direction arm = armDirection(facing);
        AABB lane = new AABB(pos.relative(arm, 1)).minmax(new AABB(pos.relative(arm, length)));
        lane = lane.inflate(
                facing.getAxis() == Direction.Axis.X ? 0.5 : 0,
                0.5,
                facing.getAxis() == Direction.Axis.Z ? 0.5 : 0);
        return !level.getEntities((Entity) null, lane, ParkingBarrierBlockEntity::blocksArm).isEmpty();
    }

    private static boolean blocksArm(Entity entity) {
        return !entity.isSpectator()
                && !(entity instanceof ItemEntity)
                && !(entity instanceof ExperienceOrb);
    }

    @Override
    protected void writeData(CompoundTag tag) {
        tag.putInt("WantedLength", wantedLength);
        tag.putInt("Length", length);
        tag.putBoolean("ComputerControl", computerControl);
        tag.putBoolean("HeldByComputer", heldByComputer);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
    }

    @Override
    protected void readData(CompoundTag tag) {
        wantedLength = tag.contains("WantedLength")
                ? Mth.clamp(tag.getInt("WantedLength"), 1, MAX_LENGTH)
                : DEFAULT_LENGTH;
        length = Mth.clamp(tag.getInt("Length"), 0, MAX_LENGTH);
        computerControl = tag.getBoolean("ComputerControl");
        heldByComputer = tag.getBoolean("HeldByComputer");
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    /** Clients only need the arm length, to draw it. */
    @Override
    protected void writeUpdateData(CompoundTag tag) {
        tag.putInt("Length", length);
    }
}
