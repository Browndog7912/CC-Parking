package com.ccparking.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class PaymentStationBlock extends TwoTallBlock {
    public static final MapCodec<PaymentStationBlock> CODEC = createCodec(PaymentStationBlock::new);

    public PaymentStationBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected MachineBlockEntity newMachineEntity(BlockPos pos, BlockState state) {
        return new PaymentStationBlockEntity(pos, state);
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
                              Hand hand, BlockHitResult hit) {
        if (holdingWrench(player)) {
            return ActionResult.PASS;
        }
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }
        if (!(world.getBlockEntity(lowerPos(state, pos)) instanceof PaymentStationBlockEntity station)) {
            return ActionResult.CONSUME;
        }
        // Sneak with an empty hand: the owner empties the cash box.
        if (player.isSneaking() && player.getMainHandStack().isEmpty()) {
            if (!station.mayManage(player)) {
                player.sendMessage(Text.translatable("message.ccparking.not_owner"), true);
            } else {
                int total = station.takeAll();
                player.sendMessage(Text.translatable("message.ccparking.collected", total), true);
                while (total > 0) {
                    ItemStack emeralds = new ItemStack(Items.EMERALD, Math.min(64, total));
                    total -= emeralds.getCount();
                    if (!player.giveItemStack(emeralds)) {
                        player.dropItem(emeralds, false);
                    }
                }
            }
        } else {
            player.openHandledScreen(station);
        }
        return ActionResult.CONSUME;
    }

    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock())
                && world.getBlockEntity(pos) instanceof PaymentStationBlockEntity station) {
            int total = station.takeAll();
            while (total > 0) {
                ItemStack emeralds = new ItemStack(Items.EMERALD, Math.min(64, total));
                total -= emeralds.getCount();
                ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), emeralds);
            }
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }
}
