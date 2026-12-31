package com.ccparking.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Base of every block in the mod. It turns the parts of the Block API that differ between
 * Minecraft versions into the simple hooks below. This is the 1.20.1 copy.
 */
public abstract class ModFacingBlock extends HorizontalDirectionalBlock {
    protected ModFacingBlock(Properties properties) {
        super(properties);
    }

    /** Right click on the block (with or without an item in hand). */
    protected InteractionResult interact(BlockState state, Level level, BlockPos pos, Player player,
                                         BlockHitResult hit) {
        return InteractionResult.PASS;
    }

    /** Runs before the block is broken by a player. */
    protected void willDestroy(Level level, BlockPos pos, BlockState state, Player player) {
    }

    /** What middle click gives, or an empty stack for the normal answer. */
    protected ItemStack cloneStack(BlockState state) {
        return ItemStack.EMPTY;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        return interact(state, level, pos, player, hit);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        willDestroy(level, pos, state, player);
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        ItemStack stack = cloneStack(state);
        return stack.isEmpty() ? super.getCloneItemStack(level, pos, state) : stack;
    }
}
