package com.ccparking.item;

import com.ccparking.CCParking;
import com.ccparking.block.MachineBlockEntity;
import com.ccparking.block.ParkingBarrierBlockEntity;
import com.ccparking.block.TicketDispenserBlockEntity;
import com.ccparking.block.TwoTallBlock;
import com.ccparking.menu.WrenchScreenHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Right-click a dispenser or station to change its settings. */
public class ParkingWrenchItem extends Item {
    public ParkingWrenchItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockState state = level.getBlockState(context.getClickedPos());
        if (player != null && CCParking.hasComputerCraft()
                && level.getBlockEntity(context.getClickedPos()) instanceof ParkingBarrierBlockEntity barrier) {
            if (!level.isClientSide) {
                if (!barrier.mayManage(player)) {
                    player.displayClientMessage(Component.translatable("message.ccparking.not_owner_settings"), true);
                } else {
                    boolean on = barrier.toggleComputerControl(player);
                    player.displayClientMessage(Component.translatable(on ? "message.ccparking.control_on"
                            : "message.ccparking.control_off"), true);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (player == null || !(state.getBlock() instanceof TwoTallBlock)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        BlockPos base = TwoTallBlock.lowerPos(state, context.getClickedPos());
        if (!(level.getBlockEntity(base) instanceof MachineBlockEntity machine)) {
            return InteractionResult.CONSUME;
        }
        if (!machine.mayManage(player)) {
            player.displayClientMessage(Component.translatable("message.ccparking.not_owner_settings"), true);
            return InteractionResult.CONSUME;
        }
        // A machine placed without an owner belongs to whoever configures it first.
        if (machine.getOwner() == null) {
            machine.setOwner(player.getUUID());
        }

        boolean dispenser = machine instanceof TicketDispenserBlockEntity;
        Component title = Component.translatable(state.getBlock().getDescriptionId());
        player.openMenu(new SimpleMenuProvider((containerId, inventory, user) ->
                new WrenchScreenHandler(containerId, ContainerLevelAccess.create(level, base),
                        WrenchScreenHandler.describe(base, dispenser)), title));
        return InteractionResult.CONSUME;
    }
}
