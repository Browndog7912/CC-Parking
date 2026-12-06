package com.ccparking.block;

import com.ccparking.ModContent;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;

/**
 * Invisible blocks that give the lowered arm its collision. The visible arm is drawn by
 * the barrier's renderer, which uses the DISPLAY=true state of this block as its model.
 */
public class ParkingBarrierArmBlock extends HorizontalFacingBlock {
    public static final MapCodec<ParkingBarrierArmBlock> CODEC = createCodec(ParkingBarrierArmBlock::new);
    public static final IntProperty OFFSET = IntProperty.of("offset", 1, ParkingBarrierBlockEntity.MAX_LENGTH);
    public static final BooleanProperty OPEN = Properties.OPEN;
    public static final BooleanProperty DISPLAY = BooleanProperty.of("display");

    private static final VoxelShape OUTLINE_X = Block.createCuboidShape(0, 11, 6, 16, 15, 10);
    private static final VoxelShape OUTLINE_Z = Block.createCuboidShape(6, 11, 0, 10, 15, 16);
    // 1.5 blocks tall, like a fence, so the closed arm cannot be jumped.
    private static final VoxelShape COLLISION_X = Block.createCuboidShape(0, 0, 6, 16, 24, 10);
    private static final VoxelShape COLLISION_Z = Block.createCuboidShape(6, 0, 0, 10, 24, 16);

    public ParkingBarrierArmBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(OFFSET, 1)
                .with(OPEN, false)
                .with(DISPLAY, false));
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, OFFSET, OPEN, DISPLAY);
    }

    @Override
    public BlockRenderType getRenderType(BlockState state) {
        return state.get(DISPLAY) ? BlockRenderType.MODEL : BlockRenderType.INVISIBLE;
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        if (state.get(OPEN)) {
            return VoxelShapes.empty();
        }
        return state.get(FACING).getAxis() == Direction.Axis.Z ? OUTLINE_X : OUTLINE_Z;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        if (state.get(OPEN)) {
            return VoxelShapes.empty();
        }
        return state.get(FACING).getAxis() == Direction.Axis.Z ? COLLISION_X : COLLISION_Z;
    }

    private static BlockPos postPos(BlockState state, BlockPos pos) {
        return pos.offset(state.get(FACING).rotateYClockwise(), -state.get(OFFSET));
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        // Breaking any part of the arm breaks the whole barrier.
        BlockPos post = postPos(state, pos);
        if (!world.isClient && world.getBlockState(post).isOf(ModContent.PARKING_BARRIER)) {
            world.breakBlock(post, !player.isCreative(), player);
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    public ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state) {
        return new ItemStack(ModContent.PARKING_BARRIER);
    }
}
