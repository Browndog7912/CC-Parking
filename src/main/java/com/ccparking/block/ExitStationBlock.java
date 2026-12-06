package com.ccparking.block;

import com.ccparking.ModContent;
import com.ccparking.item.ParkingTicketItem;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class ExitStationBlock extends TwoTallBlock {
    public static final MapCodec<ExitStationBlock> CODEC = createCodec(ExitStationBlock::new);

    public ExitStationBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected MachineBlockEntity newMachineEntity(BlockPos pos, BlockState state) {
        return new ExitStationBlockEntity(pos, state);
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
        BlockPos base = lowerPos(state, pos);
        ItemStack ticket = player.getMainHandStack();
        if (!ticket.isOf(ModContent.PARKING_TICKET)) {
            ticket = player.getOffHandStack();
        }

        ParkingTicketItem.Quote quote = ParkingTicketItem.quote(ticket, world);
        if (quote.status() == ParkingTicketItem.Status.INVALID) {
            player.sendMessage(Text.translatable("message.ccparking.hold_ticket"), true);
        } else if (!(world.getBlockEntity(base) instanceof MachineBlockEntity station)
                || !ParkingTicketItem.matches(ticket, station)) {
            player.sendMessage(Text.translatable("message.ccparking.wrong_lot"), true);
            reject(world, base, "wrong_lot", player);
            world.playSound(null, base, SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.BLOCKS, 1.0f, 1.0f);
        } else if (!quote.canLeave()) {
            player.sendMessage(Text.translatable("message.ccparking.pay_first", quote.fee()), true);
            reject(world, base, "unpaid", player);
            world.playSound(null, base, SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.BLOCKS, 1.0f, 1.0f);
        } else {
            BlockPos barrier = ParkingBarrierBlock.findNearest(world, base);
            if (barrier == null) {
                player.sendMessage(Text.translatable("message.ccparking.no_barrier"), true);
            } else if (ParkingBarrierBlock.isOpen(world, barrier)) {
                player.sendMessage(Text.translatable("message.ccparking.wait"), true);
            } else {
                String number = ParkingTicketItem.number(ticket);
                ticket.decrement(1);
                ParkingBarrierBlock.open(world, barrier);
                if (world.getBlockEntity(base) instanceof ExitStationBlockEntity exit) {
                    exit.countExit();
                    exit.listeners().fire("parking_exit", exit.getLot(), number, player.getName().getString());
                }
                world.playSound(null, base, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP,
                        SoundCategory.BLOCKS, 0.8f, 1.0f);
                player.sendMessage(Text.translatable("message.ccparking.goodbye"), true);
            }
        }
        return ActionResult.CONSUME;
    }

    private static void reject(World world, BlockPos base, String reason, PlayerEntity player) {
        if (world.getBlockEntity(base) instanceof ExitStationBlockEntity exit) {
            exit.listeners().fire("parking_rejected", exit.getLot(), reason, player.getName().getString());
        }
    }
}
