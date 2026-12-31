package com.ccparking.block;

import com.ccparking.ModContent;
import com.ccparking.menu.PaymentScreenHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.block.state.BlockState;

/** Holds the emeralds paid into a station. */
public class PaymentStationBlockEntity extends MachineBlockEntity implements MenuProvider {
    private int emeralds;
    private int totalEarned;
    private int paymentCount;

    public PaymentStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.PAYMENT_ENTITY, pos, state);
    }

    public void recordPayment(int amount) {
        emeralds += amount;
        totalEarned += amount;
        paymentCount++;
        setChanged();
    }

    public int getStoredEmeralds() {
        return emeralds;
    }

    public int getTotalEarned() {
        return totalEarned;
    }

    public int getPaymentCount() {
        return paymentCount;
    }

    public int takeAll() {
        int total = emeralds;
        emeralds = 0;
        setChanged();
        return total;
    }

    @Override
    protected void writeData(CompoundTag tag) {
        super.writeData(tag);
        tag.putInt("Emeralds", emeralds);
        tag.putInt("TotalEarned", totalEarned);
        tag.putInt("Payments", paymentCount);
    }

    @Override
    protected void readData(CompoundTag tag) {
        super.readData(tag);
        emeralds = tag.getInt("Emeralds");
        totalEarned = tag.getInt("TotalEarned");
        paymentCount = tag.getInt("Payments");
    }

    @Override
    public Component getDisplayName() {
        return getLot().isEmpty()
                ? Component.translatable("block.ccparking.payment_station")
                : Component.literal(getLot());
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new PaymentScreenHandler(containerId, inventory,
                ContainerLevelAccess.create(level, worldPosition));
    }
}
