package com.ccparking.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Base of every block in the mod. It turns the parts of the Block API that differ between
 * Minecraft versions into the simple hooks below. This is the 1.21.1 copy.
 */
public abstract class ModFacingBlock extends HorizontalDirectionalBlock {
    protected ModFacingBlock(Properties properties) {
        super(properties);
    }

    private static final Map<Class<?>, MapCodec<? extends HorizontalDirectionalBlock>> CODECS = new ConcurrentHashMap<>();

    /**
     * Block codecs are only used for data-driven block lookups, never by this mod. One is made
     * per block class from its (Properties) constructor so each block does not have to declare one.
     */
    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODECS.computeIfAbsent(getClass(), type -> HorizontalDirectionalBlock.<HorizontalDirectionalBlock>simpleCodec(properties -> {
            try {
                return type.asSubclass(HorizontalDirectionalBlock.class)
                        .getConstructor(BlockBehaviour.Properties.class).newInstance(properties);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Cannot create " + type.getName(), e);
            }
        }));
    }

    /** Right click on the block with an empty hand, or with an item the block does not use. */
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

    // In 1.21 right click is split in two. Only useWithoutItem is overridden: when it passes, the
    // game goes on to use the held item, which is what the wrench needs.
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        return interact(state, level, pos, player, hit);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        willDestroy(level, pos, state, player);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        ItemStack stack = cloneStack(state);
        return stack.isEmpty() ? super.getCloneItemStack(level, pos, state) : stack;
    }
}
