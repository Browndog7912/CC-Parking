package com.ccparking.block;

import com.ccparking.ModContent;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.util.UUID;

public class ParkingBarrierBlockEntity extends BlockEntity {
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

    public float getProgress(float tickDelta) {
        return progress < 0 ? 0 : MathHelper.lerp(tickDelta, previousProgress, progress);
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        markDirty();
    }

    public boolean mayManage(PlayerEntity player) {
        return owner == null || owner.equals(player.getUuid()) || player.hasPermissionLevel(2);
    }

    public boolean isComputerControlled() {
        return computerControl;
    }

    /** Wrench action. Returns the new setting. */
    public boolean toggleComputerControl(PlayerEntity player) {
        if (owner == null) {
            owner = player.getUuid();
        }
        computerControl = !computerControl;
        if (!computerControl) {
            release();
        }
        markDirty();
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
        markDirty();
        ParkingBarrierBlock.open(world, pos);
    }

    /** Ends a hold; the arm then comes down as soon as the lane is clear. */
    public void release() {
        if (heldByComputer) {
            heldByComputer = false;
            heldByRedstone = true;
            markDirty();
        }
    }

    /** Lowers the arm now. False if something is in the way or redstone is holding it up. */
    public boolean tryClose() {
        BlockState state = getCachedState();
        if (!state.isOf(ModContent.PARKING_BARRIER) || world.isReceivingRedstonePower(pos)
                || isLaneOccupied(world, pos, state.get(ParkingBarrierBlock.FACING))) {
            return false;
        }
        heldByComputer = false;
        markDirty();
        ParkingBarrierBlock.setOpen(world, pos, false);
        return true;
    }

    private static Direction armDirection(Direction facing) {
        return facing.rotateYClockwise();
    }

    /** Places arm blocks until the wanted length or the first obstacle. */
    void rebuildArm(World world, BlockPos pos, BlockState state) {
        Direction facing = state.get(ParkingBarrierBlock.FACING);
        removeArm(world, pos, facing);
        int placed = 0;
        for (int i = 1; i <= wantedLength; i++) {
            BlockPos target = pos.offset(armDirection(facing), i);
            if (!world.getBlockState(target).isReplaceable()) {
                break;
            }
            world.setBlockState(target, ModContent.PARKING_BARRIER_ARM.getDefaultState()
                    .with(ParkingBarrierArmBlock.FACING, facing)
                    .with(ParkingBarrierArmBlock.OFFSET, i)
                    .with(ParkingBarrierArmBlock.OPEN, state.get(ParkingBarrierBlock.OPEN)), Block.NOTIFY_ALL);
            placed = i;
        }
        length = placed;
        markDirty();
        world.updateListeners(pos, state, state, Block.NOTIFY_LISTENERS);
    }

    static void removeArm(World world, BlockPos pos, Direction facing) {
        for (int i = 1; i <= MAX_LENGTH; i++) {
            BlockPos target = pos.offset(armDirection(facing), i);
            if (isOwnArm(world.getBlockState(target), facing, i)) {
                world.setBlockState(target, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
            }
        }
    }

    private static boolean isOwnArm(BlockState state, Direction facing, int offset) {
        return state.isOf(ModContent.PARKING_BARRIER_ARM)
                && state.get(ParkingBarrierArmBlock.FACING) == facing
                && state.get(ParkingBarrierArmBlock.OFFSET) == offset;
    }

    int cycleLength(World world, BlockPos pos, BlockState state) {
        wantedLength = wantedLength % MAX_LENGTH + 1;
        rebuildArm(world, pos, state);
        return length;
    }

    void onOpenChanged(World world, BlockPos pos, Direction facing, boolean open) {
        openTicks = 0;
        clearTicks = 0;
        someonePassed = false;
        heldByRedstone = false;
        for (int i = 1; i <= length; i++) {
            BlockPos target = pos.offset(armDirection(facing), i);
            BlockState arm = world.getBlockState(target);
            if (isOwnArm(arm, facing, i)) {
                world.setBlockState(target, arm.with(ParkingBarrierArmBlock.OPEN, open), Block.NOTIFY_ALL);
            }
        }
    }

    public void tick(World world, BlockPos pos, BlockState state) {
        boolean open = state.get(ParkingBarrierBlock.OPEN);
        if (world.isClient) {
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
        if (world.isReceivingRedstonePower(pos)) {
            heldByRedstone = true;
            return;
        }
        if (isLaneOccupied(world, pos, state.get(ParkingBarrierBlock.FACING))) {
            // Never lower the arm onto someone.
            someonePassed = true;
            clearTicks = 0;
            return;
        }
        openTicks++;
        if (heldByRedstone
                || (someonePassed && ++clearTicks >= CLOSE_AFTER_PASSING)
                || openTicks >= CLOSE_IF_UNUSED) {
            ParkingBarrierBlock.setOpen(world, pos, false);
        }
    }

    private boolean isLaneOccupied(World world, BlockPos pos, Direction facing) {
        if (length == 0) {
            return false;
        }
        Direction arm = armDirection(facing);
        Box lane = new Box(pos.offset(arm, 1)).union(new Box(pos.offset(arm, length)));
        lane = lane.expand(
                facing.getAxis() == Direction.Axis.X ? 0.5 : 0,
                0.5,
                facing.getAxis() == Direction.Axis.Z ? 0.5 : 0);
        return !world.getOtherEntities(null, lane, ParkingBarrierBlockEntity::blocksArm).isEmpty();
    }

    private static boolean blocksArm(Entity entity) {
        return !entity.isSpectator()
                && !(entity instanceof ItemEntity)
                && !(entity instanceof ExperienceOrbEntity);
    }

    @Override
    protected void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putInt("WantedLength", wantedLength);
        nbt.putInt("Length", length);
        nbt.putBoolean("ComputerControl", computerControl);
        nbt.putBoolean("HeldByComputer", heldByComputer);
        if (owner != null) {
            nbt.putUuid("Owner", owner);
        }
    }

    @Override
    public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        wantedLength = nbt.contains("WantedLength")
                ? MathHelper.clamp(nbt.getInt("WantedLength"), 1, MAX_LENGTH)
                : DEFAULT_LENGTH;
        length = MathHelper.clamp(nbt.getInt("Length"), 0, MAX_LENGTH);
        computerControl = nbt.getBoolean("ComputerControl");
        heldByComputer = nbt.getBoolean("HeldByComputer");
        owner = nbt.containsUuid("Owner") ? nbt.getUuid("Owner") : null;
    }

    @Override
    public NbtCompound toInitialChunkDataNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putInt("Length", length);
        return nbt;
    }

    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }
}
