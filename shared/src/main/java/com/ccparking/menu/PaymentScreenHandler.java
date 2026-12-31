package com.ccparking.menu;

import com.ccparking.ModContent;
import com.ccparking.block.PaymentStationBlockEntity;
import com.ccparking.item.Tickets;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public class PaymentScreenHandler extends AbstractContainerMenu {
    public static final int PAY_BUTTON = 0;
    private static final int TICKET_SLOT = 0;
    private static final int EMERALD_SLOT = 1;
    private static final int PLAYER_START = 2;
    private static final int PLAYER_END = 38;

    private final Container container = new SimpleContainer(2);
    private final ContainerLevelAccess access;
    private final ContainerData data;

    public PaymentScreenHandler(int containerId, Inventory playerInventory, ContainerLevelAccess access) {
        super(ModContent.PAYMENT_MENU, containerId);
        this.access = access;

        Level level = playerInventory.player.level();
        // The server works out the numbers; the client only receives them.
        this.data = level.isClientSide ? new SimpleContainerData(3) : new ContainerData() {
            @Override
            public int get(int index) {
                Tickets.Quote quote = quoteHere(level);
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
            public int getCount() {
                return 3;
            }
        };
        addDataSlots(data);

        addSlot(new Slot(container, TICKET_SLOT, 22, 22) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModContent.PARKING_TICKET);
            }
        });
        addSlot(new Slot(container, EMERALD_SLOT, 22, 50) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.EMERALD);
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
    private Tickets.Quote quoteHere(Level level) {
        ItemStack ticket = container.getItem(TICKET_SLOT);
        Tickets.Quote quote = Tickets.quote(ticket, level);
        boolean accepted = access.evaluate((world, pos) -> world.getBlockEntity(pos) instanceof PaymentStationBlockEntity station
                && Tickets.matches(ticket, station), false);
        if (quote.status() != Tickets.Status.INVALID && !accepted) {
            return new Tickets.Quote(Tickets.Status.WRONG_LOT, 0, quote.parkedTicks());
        }
        return quote;
    }

    public Tickets.Status getStatus() {
        return Tickets.Status.values()[data.get(0)];
    }

    public int getFee() {
        return data.get(1);
    }

    public int getParkedSeconds() {
        return data.get(2);
    }

    public boolean canPay() {
        Tickets.Status status = getStatus();
        boolean owes = status == Tickets.Status.UNPAID || status == Tickets.Status.OVERSTAYED;
        ItemStack emeralds = slots.get(EMERALD_SLOT).getItem();
        return owes && (getFee() == 0 || emeralds.getCount() >= getFee());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != PAY_BUTTON || player.level().isClientSide) {
            return false;
        }
        // Checked again on the server: the client's button state is not trusted.
        if (!canPay()) {
            return false;
        }
        ItemStack ticket = container.getItem(TICKET_SLOT);
        int fee = quoteHere(player.level()).fee();
        ItemStack emeralds = container.getItem(EMERALD_SLOT);
        if (emeralds.getCount() < fee) {
            return false;
        }
        emeralds.shrink(fee);
        Tickets.markPaid(ticket, player.level());
        container.setChanged();
        access.execute((world, pos) -> {
            if (world.getBlockEntity(pos) instanceof PaymentStationBlockEntity station) {
                station.recordPayment(fee);
                station.listeners().fire("parking_payment", station.getLot(),
                        Tickets.number(ticket), fee, player.getName().getString());
            }
            world.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.BLOCKS, 0.8f, 1.2f);
        });
        broadcastChanges();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < PLAYER_START) {
            if (!moveItemStackTo(stack, PLAYER_START, PLAYER_END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.is(ModContent.PARKING_TICKET)) {
            if (!moveItemStackTo(stack, TICKET_SLOT, TICKET_SLOT + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.is(Items.EMERALD)) {
            if (!moveItemStackTo(stack, EMERALD_SLOT, EMERALD_SLOT + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModContent.PAYMENT_STATION);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        // Hand back the ticket and any unspent emeralds.
        access.execute((world, pos) -> clearContainer(player, container));
    }
}
