package com.ccparking.block;

import com.ccparking.ModContent;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** The barrier post. FACING is the direction of travel; the arm reaches to its right. */
public class ParkingBarrierBlock extends HorizontalFacingBlock implements BlockEntityProvider {
    public static final MapCodec<ParkingBarrierBlock> CODEC = createCodec(ParkingBarrierBlock::new);
    public static final BooleanProperty OPEN = Properties.OPEN;

    private static final int SEARCH_RADIUS = 8;
    private static final int SEARCH_HEIGHT = 2;
    private static final VoxelShape SHAPE = Block.createCuboidShape(4, 0, 4, 12, 16, 12);
    private static final VoxelShape COLLISION = Block.createCuboidShape(4, 0, 4, 12, 24, 12);

    public ParkingBarrierBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(OPEN, false));
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(FACING, context.getHorizontalPlayerFacing());
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return COLLISION;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new ParkingBarrierBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (type != ModContent.BARRIER_ENTITY) {
            return null;
        }
        return (tickWorld, pos, tickState, entity) -> {
            if (entity instanceof ParkingBarrierBlockEntity barrier) {
                barrier.tick(tickWorld, pos, tickState);
            }
        };
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!world.isClient && world.getBlockEntity(pos) instanceof ParkingBarrierBlockEntity barrier) {
            if (placer != null) {
                barrier.setOwner(placer.getUuid());
            }
            barrier.rebuildArm(world, pos, state);
            if (world.isReceivingRedstonePower(pos)) {
                open(world, pos);
            }
        }
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
                              Hand hand, BlockHitResult hit) {
        if (!player.isSneaking() || !player.getMainHandStack().isEmpty() || state.get(OPEN)) {
            return ActionResult.PASS;
        }
        if (!world.isClient && world.getBlockEntity(pos) instanceof ParkingBarrierBlockEntity barrier) {
            int placed = barrier.cycleLength(world, pos, state);
            player.sendMessage(Text.translatable("message.ccparking.arm_length", placed), true);
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock,
                               BlockPos sourcePos, boolean notify) {
        if (!world.isClient && !state.get(OPEN) && world.isReceivingRedstonePower(pos)) {
            open(world, pos);
        }
    }

    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock())) {
            ParkingBarrierBlockEntity.removeArm(world, pos, state.get(FACING));
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    public static boolean isOpen(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return state.isOf(ModContent.PARKING_BARRIER) && state.get(OPEN);
    }

    public static void open(World world, BlockPos pos) {
        setOpen(world, pos, true);
    }

    static void setOpen(World world, BlockPos pos, boolean open) {
        BlockState state = world.getBlockState(pos);
        if (!state.isOf(ModContent.PARKING_BARRIER) || state.get(OPEN) == open) {
            return;
        }
        world.setBlockState(pos, state.with(OPEN, open), Block.NOTIFY_ALL);
        if (world.getBlockEntity(pos) instanceof ParkingBarrierBlockEntity barrier) {
            barrier.onOpenChanged(world, pos, state.get(FACING), open);
            barrier.listeners().fire("parking_barrier", open);
        }
        world.playSound(null, pos,
                open ? SoundEvents.BLOCK_IRON_TRAPDOOR_OPEN : SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE,
                SoundCategory.BLOCKS, 1.0f, 0.8f);
    }

    /** Closest barrier within 8 blocks sideways and 2 up or down, or null. */
    public static BlockPos findNearest(World world, BlockPos from) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(
                from.add(-SEARCH_RADIUS, -SEARCH_HEIGHT, -SEARCH_RADIUS),
                from.add(SEARCH_RADIUS, SEARCH_HEIGHT, SEARCH_RADIUS))) {
            if (world.getBlockState(pos).isOf(ModContent.PARKING_BARRIER)) {
                double distance = pos.getSquaredDistance(from);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = pos.toImmutable();
                }
            }
        }
        return best;
    }
}
