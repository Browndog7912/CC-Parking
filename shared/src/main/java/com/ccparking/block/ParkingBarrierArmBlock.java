package com.ccparking.block;

import com.ccparking.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Invisible blocks that give the lowered arm its collision. The visible arm is drawn by
 * the barrier's renderer, which uses the DISPLAY=true state of this block as its model.
 */
public class ParkingBarrierArmBlock extends ModFacingBlock {
    public static final IntegerProperty OFFSET = IntegerProperty.create("offset", 1, ParkingBarrierBlockEntity.MAX_LENGTH);
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final BooleanProperty DISPLAY = BooleanProperty.create("display");

    private static final VoxelShape OUTLINE_X = Block.box(0, 11, 6, 16, 15, 10);
    private static final VoxelShape OUTLINE_Z = Block.box(6, 11, 0, 10, 15, 16);
    // 1.5 blocks tall, like a fence, so the closed arm cannot be jumped.
    private static final VoxelShape COLLISION_X = Block.box(0, 0, 6, 16, 24, 10);
    private static final VoxelShape COLLISION_Z = Block.box(6, 0, 0, 10, 24, 16);

    public ParkingBarrierArmBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(OFFSET, 1)
                .setValue(OPEN, false)
                .setValue(DISPLAY, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OFFSET, OPEN, DISPLAY);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return state.getValue(DISPLAY) ? RenderShape.MODEL : RenderShape.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(OPEN)) {
            return Shapes.empty();
        }
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? OUTLINE_X : OUTLINE_Z;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        if (state.getValue(OPEN)) {
            return Shapes.empty();
        }
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? COLLISION_X : COLLISION_Z;
    }

    private static BlockPos postPos(BlockState state, BlockPos pos) {
        return pos.relative(state.getValue(FACING).getClockWise(), -state.getValue(OFFSET));
    }

    @Override
    protected void willDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // Breaking any part of the arm breaks the whole barrier.
        BlockPos post = postPos(state, pos);
        if (!level.isClientSide && level.getBlockState(post).is(ModContent.PARKING_BARRIER)) {
            level.destroyBlock(post, !player.isCreative(), player);
        }
    }

    @Override
    protected ItemStack cloneStack(BlockState state) {
        return new ItemStack(ModContent.PARKING_BARRIER);
    }
}
