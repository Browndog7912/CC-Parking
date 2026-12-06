package com.ccparking;

import com.ccparking.block.ExitStationBlock;
import com.ccparking.block.ExitStationBlockEntity;
import com.ccparking.block.ParkingBarrierArmBlock;
import com.ccparking.block.ParkingBarrierBlock;
import com.ccparking.block.ParkingBarrierBlockEntity;
import com.ccparking.block.PaymentStationBlock;
import com.ccparking.block.PaymentStationBlockEntity;
import com.ccparking.block.TicketDispenserBlock;
import com.ccparking.block.TicketDispenserBlockEntity;
import com.ccparking.item.ParkingTicketItem;
import com.ccparking.item.ParkingWrenchItem;
import com.ccparking.screen.PaymentScreenHandler;
import com.ccparking.screen.WrenchScreenHandler;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.text.Text;

public final class ModContent {
    public static final Block PARKING_BARRIER = new ParkingBarrierBlock(machine(MapColor.YELLOW));
    public static final Block PARKING_BARRIER_ARM = new ParkingBarrierArmBlock(AbstractBlock.Settings.create()
            .mapColor(MapColor.RED)
            .strength(1.5f)
            .sounds(BlockSoundGroup.METAL)
            .nonOpaque()
            .dropsNothing()
            .pistonBehavior(PistonBehavior.BLOCK));
    public static final Block TICKET_DISPENSER = new TicketDispenserBlock(machine(MapColor.YELLOW));
    public static final Block PAYMENT_STATION = new PaymentStationBlock(machine(MapColor.BLUE));
    public static final Block EXIT_STATION = new ExitStationBlock(machine(MapColor.GRAY));

    public static final Item PARKING_TICKET = new ParkingTicketItem(new Item.Settings().maxCount(1));

    public static final Item PARKING_WRENCH = new ParkingWrenchItem(new Item.Settings().maxCount(1));

    public static BlockEntityType<ParkingBarrierBlockEntity> BARRIER_ENTITY;
    public static BlockEntityType<TicketDispenserBlockEntity> DISPENSER_ENTITY;
    public static BlockEntityType<ExitStationBlockEntity> EXIT_ENTITY;
    public static BlockEntityType<PaymentStationBlockEntity> PAYMENT_ENTITY;
    public static ScreenHandlerType<PaymentScreenHandler> PAYMENT_SCREEN_HANDLER;
    public static ScreenHandlerType<WrenchScreenHandler> WRENCH_SCREEN_HANDLER;

    private ModContent() {
    }

    private static AbstractBlock.Settings machine(MapColor color) {
        return AbstractBlock.Settings.create()
                .mapColor(color)
                .strength(3.0f, 6.0f)
                .requiresTool()
                .sounds(BlockSoundGroup.METAL)
                .nonOpaque()
                .pistonBehavior(PistonBehavior.BLOCK);
    }

    private static void blockWithItem(String name, Block block) {
        Registry.register(Registries.BLOCK, CCParking.id(name), block);
        Registry.register(Registries.ITEM, CCParking.id(name), new BlockItem(block, new Item.Settings()));
    }

    public static void register() {
        blockWithItem("parking_barrier", PARKING_BARRIER);
        blockWithItem("ticket_dispenser", TICKET_DISPENSER);
        blockWithItem("payment_station", PAYMENT_STATION);
        blockWithItem("exit_station", EXIT_STATION);
        // The arm is placed by the barrier itself, so it has no item.
        Registry.register(Registries.BLOCK, CCParking.id("parking_barrier_arm"), PARKING_BARRIER_ARM);
        Registry.register(Registries.ITEM, CCParking.id("parking_ticket"), PARKING_TICKET);

        BARRIER_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, CCParking.id("parking_barrier"),
                FabricBlockEntityTypeBuilder.create(ParkingBarrierBlockEntity::new, PARKING_BARRIER).build());
        PAYMENT_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, CCParking.id("payment_station"),
                FabricBlockEntityTypeBuilder.create(PaymentStationBlockEntity::new, PAYMENT_STATION).build());

        DISPENSER_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, CCParking.id("ticket_dispenser"),
                FabricBlockEntityTypeBuilder.create(TicketDispenserBlockEntity::new, TICKET_DISPENSER).build());
        EXIT_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, CCParking.id("exit_station"),
                FabricBlockEntityTypeBuilder.create(ExitStationBlockEntity::new, EXIT_STATION).build());
        Registry.register(Registries.ITEM, CCParking.id("parking_wrench"), PARKING_WRENCH);

        WRENCH_SCREEN_HANDLER = Registry.register(Registries.SCREEN_HANDLER, CCParking.id("wrench"),
                new ExtendedScreenHandlerType<WrenchScreenHandler>((syncId, inventory, buf) ->
                        new WrenchScreenHandler(syncId, buf.readBoolean(), ParkingSettings.read(buf),
                                ScreenHandlerContext.EMPTY)));

        PAYMENT_SCREEN_HANDLER = Registry.register(Registries.SCREEN_HANDLER, CCParking.id("payment_station"),
                new ExtendedScreenHandlerType<PaymentScreenHandler>((syncId, inventory, buf) -> {
                    buf.readBlockPos();
                    return new PaymentScreenHandler(syncId, inventory, ScreenHandlerContext.EMPTY);
                }));

        ItemGroup group = FabricItemGroup.builder()
                .icon(() -> new ItemStack(PARKING_BARRIER))
                .displayName(Text.translatable("itemGroup.ccparking"))
                .entries((context, entries) -> {
                    entries.add(PARKING_BARRIER);
                    entries.add(TICKET_DISPENSER);
                    entries.add(PAYMENT_STATION);
                    entries.add(EXIT_STATION);
                    entries.add(PARKING_WRENCH);
                })
                .build();
        Registry.register(Registries.ITEM_GROUP, CCParking.id("main"), group);
    }
}
