package com.ccparking.block;

import com.ccparking.ModContent;
import com.ccparking.screen.PaymentScreenHandler;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

/** Holds the emeralds paid into a station. */
public class PaymentStationBlockEntity extends MachineBlockEntity implements ExtendedScreenHandlerFactory {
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
        markDirty();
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
        markDirty();
        return total;
    }

    @Override
    protected void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putInt("Emeralds", emeralds);
        nbt.putInt("TotalEarned", totalEarned);
        nbt.putInt("Payments", paymentCount);
    }

    @Override
    public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        emeralds = nbt.getInt("Emeralds");
        totalEarned = nbt.getInt("TotalEarned");
        paymentCount = nbt.getInt("Payments");
    }

    @Override
    public Text getDisplayName() {
        return getLot().isEmpty()
                ? Text.translatable("block.ccparking.payment_station")
                : Text.literal(getLot());
    }

    @Override
    public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity player) {
        return new PaymentScreenHandler(syncId, inventory, ScreenHandlerContext.create(world, pos));
    }

    @Override
    public void writeScreenOpeningData(ServerPlayerEntity player, PacketByteBuf buf) {
        buf.writeBlockPos(pos);
    }
}
