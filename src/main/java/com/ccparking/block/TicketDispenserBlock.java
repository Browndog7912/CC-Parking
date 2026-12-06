package com.ccparking.block;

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

public class TicketDispenserBlock extends TwoTallBlock {
    public static final MapCodec<TicketDispenserBlock> CODEC = createCodec(TicketDispenserBlock::new);

    public TicketDispenserBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected MachineBlockEntity newMachineEntity(BlockPos pos, BlockState state) {
        return new TicketDispenserBlockEntity(pos, state);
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
        BlockPos barrier = ParkingBarrierBlock.findNearest(world, base);
        if (barrier == null) {
            player.sendMessage(Text.translatable("message.ccparking.no_barrier"), true);
        } else if (ParkingBarrierBlock.isOpen(world, barrier)) {
            // Stops one driver collecting a pile of tickets.
            player.sendMessage(Text.translatable("message.ccparking.wait"), true);
        } else if (world.getBlockEntity(base) instanceof TicketDispenserBlockEntity dispenser) {
            ItemStack ticket = ParkingTicketItem.issue(world, dispenser);
            String number = ParkingTicketItem.number(ticket);
            if (!player.giveItemStack(ticket)) {
                player.dropItem(ticket, false);
            }
            ParkingBarrierBlock.open(world, barrier);
            dispenser.countTicket();
            dispenser.listeners().fire("parking_ticket_issued", dispenser.getLot(),
                    number, player.getName().getString());
            world.playSound(null, base, SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.BLOCKS, 1.0f, 1.0f);
            player.sendMessage(Text.translatable("message.ccparking.ticket_issued"), true);
        }
        return ActionResult.CONSUME;
    }
}
