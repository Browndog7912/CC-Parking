package com.ccparking.block;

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

public class TicketDispenserBlock extends TwoTallBlock {
    public TicketDispenserBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MachineBlockEntity newMachineEntity(BlockPos pos, BlockState state) {
        return new TicketDispenserBlockEntity(pos, state);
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
        BlockPos barrier = ParkingBarrierBlock.findNearest(level, base);
        if (barrier == null) {
            player.displayClientMessage(Component.translatable("message.ccparking.no_barrier"), true);
        } else if (ParkingBarrierBlock.isOpen(level, barrier)) {
            // Stops one driver collecting a pile of tickets.
            player.displayClientMessage(Component.translatable("message.ccparking.wait"), true);
        } else if (level.getBlockEntity(base) instanceof TicketDispenserBlockEntity dispenser) {
            ItemStack ticket = Tickets.issue(level, dispenser);
            String number = Tickets.number(ticket);
            if (!player.getInventory().add(ticket)) {
                player.drop(ticket, false);
            }
            ParkingBarrierBlock.open(level, barrier);
            dispenser.countTicket();
            dispenser.listeners().fire("parking_ticket_issued", dispenser.getLot(),
                    number, player.getName().getString());
            level.playSound(null, base, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0f, 1.0f);
            player.displayClientMessage(Component.translatable("message.ccparking.ticket_issued"), true);
        }
        return InteractionResult.CONSUME;
    }
}
