package com.ccparking.item;

import com.ccparking.CCParking;
import com.ccparking.ParkingSettings;
import com.ccparking.block.MachineBlockEntity;
import com.ccparking.block.ParkingBarrierBlockEntity;
import com.ccparking.block.TicketDispenserBlockEntity;
import com.ccparking.block.TwoTallBlock;
import com.ccparking.screen.WrenchScreenHandler;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Right-click a dispenser or station to change its settings. */
public class ParkingWrenchItem extends Item {
    public ParkingWrenchItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        PlayerEntity player = context.getPlayer();
        BlockState state = world.getBlockState(context.getBlockPos());
        if (player != null && CCParking.hasComputerCraft()
                && world.getBlockEntity(context.getBlockPos()) instanceof ParkingBarrierBlockEntity barrier) {
            if (!world.isClient) {
                if (!barrier.mayManage(player)) {
                    player.sendMessage(Text.translatable("message.ccparking.not_owner_settings"), true);
                } else {
                    boolean on = barrier.toggleComputerControl(player);
                    player.sendMessage(Text.translatable(on ? "message.ccparking.control_on"
                            : "message.ccparking.control_off"), true);
                }
            }
            return ActionResult.success(world.isClient);
        }
        if (player == null || !(state.getBlock() instanceof TwoTallBlock)) {
            return ActionResult.PASS;
        }
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }
        BlockPos base = TwoTallBlock.lowerPos(state, context.getBlockPos());
        if (!(world.getBlockEntity(base) instanceof MachineBlockEntity machine)) {
            return ActionResult.CONSUME;
        }
        if (!machine.mayManage(player)) {
            player.sendMessage(Text.translatable("message.ccparking.not_owner_settings"), true);
            return ActionResult.CONSUME;
        }
        // A machine placed without an owner belongs to whoever configures it first.
        if (machine.getOwner() == null) {
            machine.setOwner(player.getUuid());
        }

        boolean dispenser = machine instanceof TicketDispenserBlockEntity;
        Text title = Text.translatable(state.getBlock().getTranslationKey());
        player.openHandledScreen(new ExtendedScreenHandlerFactory() {
            @Override
            public Text getDisplayName() {
                return title;
            }

            @Override
            public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity user) {
                return new WrenchScreenHandler(syncId, dispenser, machine.settings(),
                        ScreenHandlerContext.create(world, base));
            }

            @Override
            public void writeScreenOpeningData(ServerPlayerEntity user, PacketByteBuf buf) {
                buf.writeBoolean(dispenser);
                ParkingSettings settings = machine.settings();
                settings.write(buf);
            }
        });
        return ActionResult.CONSUME;
    }
}
