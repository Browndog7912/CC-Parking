package com.ccparking.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class PaymentStationBlock extends TwoTallBlock {
    public PaymentStationBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MachineBlockEntity newMachineEntity(BlockPos pos, BlockState state) {
        return new PaymentStationBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult interact(BlockState state, Level level, BlockPos pos, Player player,
                                         BlockHitResult hit) {
        if (holdingWrench(player)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(lowerPos(state, pos)) instanceof PaymentStationBlockEntity station)) {
            return InteractionResult.CONSUME;
        }
        // Sneak with an empty hand: the owner empties the cash box.
        if (player.isShiftKeyDown() && player.getMainHandItem().isEmpty()) {
            if (!station.mayManage(player)) {
                player.displayClientMessage(Component.translatable("message.ccparking.not_owner"), true);
            } else {
                int total = station.takeAll();
                player.displayClientMessage(Component.translatable("message.ccparking.collected", total), true);
                while (total > 0) {
                    ItemStack emeralds = new ItemStack(Items.EMERALD, Math.min(64, total));
                    total -= emeralds.getCount();
                    if (!player.getInventory().add(emeralds)) {
                        player.drop(emeralds, false);
                    }
                }
            }
        } else {
            player.openMenu(station);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())
                && level.getBlockEntity(pos) instanceof PaymentStationBlockEntity station) {
            int total = station.takeAll();
            while (total > 0) {
                ItemStack emeralds = new ItemStack(Items.EMERALD, Math.min(64, total));
                total -= emeralds.getCount();
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), emeralds);
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
