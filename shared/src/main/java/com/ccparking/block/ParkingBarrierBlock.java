package com.ccparking.block;

import com.ccparking.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The barrier post. FACING is the direction of travel; the arm reaches to its right. */
public class ParkingBarrierBlock extends ModFacingBlock implements EntityBlock {
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    private static final int SEARCH_RADIUS = 8;
    private static final int SEARCH_HEIGHT = 2;
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 16, 12);
    private static final VoxelShape COLLISION = Block.box(4, 0, 4, 12, 24, 12);

    public ParkingBarrierBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return COLLISION;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ParkingBarrierBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (type != ModContent.BARRIER_ENTITY) {
            return null;
        }
        return (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof ParkingBarrierBlockEntity barrier) {
                barrier.tick(tickLevel, pos, tickState);
            }
        };
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ParkingBarrierBlockEntity barrier) {
            if (placer != null) {
                barrier.setOwner(placer.getUUID());
            }
            barrier.rebuildArm(level, pos, state);
            if (level.hasNeighborSignal(pos)) {
                open(level, pos);
            }
        }
    }

    @Override
    protected InteractionResult interact(BlockState state, Level level, BlockPos pos, Player player,
                                         BlockHitResult hit) {
        if (!player.isShiftKeyDown() || !player.getMainHandItem().isEmpty() || state.getValue(OPEN)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ParkingBarrierBlockEntity barrier) {
            int placed = barrier.cycleLength(level, pos, state);
            player.displayClientMessage(Component.translatable("message.ccparking.arm_length", placed), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                BlockPos fromPos, boolean moved) {
        if (!level.isClientSide && !state.getValue(OPEN) && level.hasNeighborSignal(pos)) {
            open(level, pos);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            ParkingBarrierBlockEntity.removeArm(level, pos, state.getValue(FACING));
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    public static boolean isOpen(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(ModContent.PARKING_BARRIER) && state.getValue(OPEN);
    }

    public static void open(Level level, BlockPos pos) {
        setOpen(level, pos, true);
    }

    static void setOpen(Level level, BlockPos pos, boolean open) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(ModContent.PARKING_BARRIER) || state.getValue(OPEN) == open) {
            return;
        }
        level.setBlock(pos, state.setValue(OPEN, open), Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof ParkingBarrierBlockEntity barrier) {
            barrier.onOpenChanged(level, pos, state.getValue(FACING), open);
            barrier.listeners().fire("parking_barrier", open);
        }
        level.playSound(null, pos,
                open ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE,
                SoundSource.BLOCKS, 1.0f, 0.8f);
    }

    /** Closest barrier within 8 blocks sideways and 2 up or down, or null. */
    public static BlockPos findNearest(Level level, BlockPos from) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(
                from.offset(-SEARCH_RADIUS, -SEARCH_HEIGHT, -SEARCH_RADIUS),
                from.offset(SEARCH_RADIUS, SEARCH_HEIGHT, SEARCH_RADIUS))) {
            if (level.getBlockState(pos).is(ModContent.PARKING_BARRIER)) {
                double distance = pos.distSqr(from);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = pos.immutable();
                }
            }
        }
        return best;
    }
}
