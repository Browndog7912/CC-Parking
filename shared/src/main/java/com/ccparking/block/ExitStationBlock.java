package com.ccparking.block;

import com.ccparking.ModContent;
import com.ccparking.item.Tickets;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class ExitStationBlock extends TwoTallBlock {
    public ExitStationBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MachineBlockEntity newMachineEntity(BlockPos pos, BlockState state) {
        return new ExitStationBlockEntity(pos, state);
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
        BlockPos base = lowerPos(state, pos);
        ItemStack ticket = player.getMainHandItem();
        if (!ticket.is(ModContent.PARKING_TICKET)) {
            ticket = player.getOffhandItem();
        }

        Tickets.Quote quote = Tickets.quote(ticket, level);
        if (quote.status() == Tickets.Status.INVALID) {
            player.displayClientMessage(Component.translatable("message.ccparking.hold_ticket"), true);
        } else if (!(level.getBlockEntity(base) instanceof MachineBlockEntity station)
                || !Tickets.matches(ticket, station)) {
            player.displayClientMessage(Component.translatable("message.ccparking.wrong_lot"), true);
            reject(level, base, "wrong_lot", player);
            level.playSound(null, base, SoundEvents.VILLAGER_NO, SoundSource.BLOCKS, 1.0f, 1.0f);
        } else if (!quote.canLeave()) {
            player.displayClientMessage(Component.translatable("message.ccparking.pay_first", quote.fee()), true);
            reject(level, base, "unpaid", player);
            level.playSound(null, base, SoundEvents.VILLAGER_NO, SoundSource.BLOCKS, 1.0f, 1.0f);
        } else {
            BlockPos barrier = ParkingBarrierBlock.findNearest(level, base);
            if (barrier == null) {
                player.displayClientMessage(Component.translatable("message.ccparking.no_barrier"), true);
            } else if (ParkingBarrierBlock.isOpen(level, barrier)) {
                player.displayClientMessage(Component.translatable("message.ccparking.wait"), true);
            } else {
                String number = Tickets.number(ticket);
                ticket.shrink(1);
                ParkingBarrierBlock.open(level, barrier);
                if (level.getBlockEntity(base) instanceof ExitStationBlockEntity exit) {
                    exit.countExit();
                    exit.listeners().fire("parking_exit", exit.getLot(), number, player.getName().getString());
                }
                level.playSound(null, base, SoundEvents.EXPERIENCE_ORB_PICKUP,
                        SoundSource.BLOCKS, 0.8f, 1.0f);
                player.displayClientMessage(Component.translatable("message.ccparking.goodbye"), true);
            }
        }
        return InteractionResult.CONSUME;
    }

    private static void reject(Level level, BlockPos base, String reason, Player player) {
        if (level.getBlockEntity(base) instanceof ExitStationBlockEntity exit) {
            exit.listeners().fire("parking_rejected", exit.getLot(), reason, player.getName().getString());
        }
    }
}
