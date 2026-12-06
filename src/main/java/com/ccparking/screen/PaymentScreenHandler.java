package com.ccparking.screen;

import com.ccparking.ModContent;
import com.ccparking.block.PaymentStationBlockEntity;
import com.ccparking.item.ParkingTicketItem;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.slot.Slot;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;

public class PaymentScreenHandler extends ScreenHandler {
    public static final int PAY_BUTTON = 0;
    private static final int TICKET_SLOT = 0;
    private static final int EMERALD_SLOT = 1;
    private static final int PLAYER_START = 2;
    private static final int PLAYER_END = 38;

    private final Inventory inventory = new SimpleInventory(2);
    private final ScreenHandlerContext context;
    private final PropertyDelegate properties;

    public PaymentScreenHandler(int syncId, PlayerInventory playerInventory, ScreenHandlerContext context) {
        super(ModContent.PAYMENT_SCREEN_HANDLER, syncId);
        this.context = context;

        World world = playerInventory.player.getWorld();
        // The server works out the numbers; the client only receives them.
        this.properties = world.isClient ? new ArrayPropertyDelegate(3) : new PropertyDelegate() {
            @Override
            public int get(int index) {
                ParkingTicketItem.Quote quote = quoteHere(world);
                return switch (index) {
                    case 0 -> quote.status().ordinal();
                    case 1 -> quote.fee();
                    default -> (int) Math.min(Short.MAX_VALUE, quote.parkedTicks() / 20);
                };
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int size() {
                return 3;
            }
        };
        addProperties(properties);

        addSlot(new Slot(inventory, TICKET_SLOT, 22, 22) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return stack.isOf(ModContent.PARKING_TICKET);
            }
        });
        addSlot(new Slot(inventory, EMERALD_SLOT, 22, 50) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return stack.isOf(Items.EMERALD);
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, 8 + column * 18, 142));
        }
    }

    /** The ticket's quote, or WRONG_LOT if this station does not serve it. Server side only. */
    private ParkingTicketItem.Quote quoteHere(World world) {
        ItemStack ticket = inventory.getStack(TICKET_SLOT);
        ParkingTicketItem.Quote quote = ParkingTicketItem.quote(ticket, world);
        boolean accepted = context.get((w, pos) -> w.getBlockEntity(pos) instanceof PaymentStationBlockEntity station
                && ParkingTicketItem.matches(ticket, station), false);
        if (quote.status() != ParkingTicketItem.Status.INVALID && !accepted) {
            return new ParkingTicketItem.Quote(ParkingTicketItem.Status.WRONG_LOT, 0, quote.parkedTicks());
        }
        return quote;
    }

    public ParkingTicketItem.Status getStatus() {
        return ParkingTicketItem.Status.values()[properties.get(0)];
    }

    public int getFee() {
        return properties.get(1);
    }

    public int getParkedSeconds() {
        return properties.get(2);
    }

    public boolean canPay() {
        ParkingTicketItem.Status status = getStatus();
        boolean owes = status == ParkingTicketItem.Status.UNPAID || status == ParkingTicketItem.Status.OVERSTAYED;
        ItemStack emeralds = slots.get(EMERALD_SLOT).getStack();
        return owes && (getFee() == 0 || emeralds.getCount() >= getFee());
    }

    @Override
    public boolean onButtonClick(PlayerEntity player, int id) {
        if (id != PAY_BUTTON || player.getWorld().isClient) {
            return false;
        }
        // Checked again on the server: the client's button state is not trusted.
        if (!canPay()) {
            return false;
        }
        ItemStack ticket = inventory.getStack(TICKET_SLOT);
        int fee = quoteHere(player.getWorld()).fee();
        ItemStack emeralds = inventory.getStack(EMERALD_SLOT);
        if (emeralds.getCount() < fee) {
            return false;
        }
        emeralds.decrement(fee);
        ParkingTicketItem.markPaid(ticket, player.getWorld());
        inventory.markDirty();
        context.run((world, pos) -> {
            if (world.getBlockEntity(pos) instanceof PaymentStationBlockEntity station) {
                station.recordPayment(fee);
                station.listeners().fire("parking_payment", station.getLot(),
                        ParkingTicketItem.number(ticket), fee, player.getName().getString());
            }
            world.playSound(null, pos, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP,
                    SoundCategory.BLOCKS, 0.8f, 1.2f);
        });
        sendContentUpdates();
        return true;
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack();
        ItemStack original = stack.copy();

        if (index < PLAYER_START) {
            if (!insertItem(stack, PLAYER_START, PLAYER_END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.isOf(ModContent.PARKING_TICKET)) {
            if (!insertItem(stack, TICKET_SLOT, TICKET_SLOT + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.isOf(Items.EMERALD)) {
            if (!insertItem(stack, EMERALD_SLOT, EMERALD_SLOT + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.setStack(ItemStack.EMPTY);
        } else {
            slot.markDirty();
        }
        return original;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return canUse(context, player, ModContent.PAYMENT_STATION);
    }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        // Hand back the ticket and any unspent emeralds.
        context.run((world, pos) -> dropInventory(player, inventory));
    }
}
