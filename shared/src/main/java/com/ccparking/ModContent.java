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
import com.ccparking.menu.PaymentScreenHandler;
import com.ccparking.menu.WrenchScreenHandler;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Everything the mod adds. The objects are created here and handed to the loader for
 * registration, so the same code works on Fabric and NeoForge.
 */
public final class ModContent {
    public static final Block PARKING_BARRIER = new ParkingBarrierBlock(machine(MapColor.COLOR_YELLOW));
    public static final Block PARKING_BARRIER_ARM = new ParkingBarrierArmBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_RED)
            .strength(1.5f)
            .sound(SoundType.METAL)
            .noOcclusion()
            .noLootTable()
            .pushReaction(PushReaction.BLOCK));
    public static final Block TICKET_DISPENSER = new TicketDispenserBlock(machine(MapColor.COLOR_YELLOW));
    public static final Block PAYMENT_STATION = new PaymentStationBlock(machine(MapColor.COLOR_BLUE));
    public static final Block EXIT_STATION = new ExitStationBlock(machine(MapColor.COLOR_GRAY));

    public static final Item PARKING_TICKET = new ParkingTicketItem(new Item.Properties().stacksTo(1));
    public static final Item PARKING_WRENCH = new ParkingWrenchItem(new Item.Properties().stacksTo(1));

    public static final BlockEntityType<ParkingBarrierBlockEntity> BARRIER_ENTITY =
            BlockEntityType.Builder.of(ParkingBarrierBlockEntity::new, PARKING_BARRIER).build(null);
    public static final BlockEntityType<PaymentStationBlockEntity> PAYMENT_ENTITY =
            BlockEntityType.Builder.of(PaymentStationBlockEntity::new, PAYMENT_STATION).build(null);
    public static final BlockEntityType<TicketDispenserBlockEntity> DISPENSER_ENTITY =
            BlockEntityType.Builder.of(TicketDispenserBlockEntity::new, TICKET_DISPENSER).build(null);
    public static final BlockEntityType<ExitStationBlockEntity> EXIT_ENTITY =
            BlockEntityType.Builder.of(ExitStationBlockEntity::new, EXIT_STATION).build(null);

    // The client copies are filled in by the server's menu data, see the menu classes.
    public static final MenuType<PaymentScreenHandler> PAYMENT_MENU = new MenuType<>(
            (id, inventory) -> new PaymentScreenHandler(id, inventory, ContainerLevelAccess.NULL),
            FeatureFlags.VANILLA_SET);
    public static final MenuType<WrenchScreenHandler> WRENCH_MENU = new MenuType<>(
            (id, inventory) -> new WrenchScreenHandler(id, ContainerLevelAccess.NULL,
                    new SimpleContainerData(WrenchScreenHandler.DATA_SIZE)),
            FeatureFlags.VANILLA_SET);

    public static final CreativeModeTab TAB = CreativeModeTab.builder()
            .icon(() -> new ItemStack(PARKING_BARRIER))
            .title(Component.translatable("itemGroup.ccparking"))
            .displayItems((parameters, output) -> {
                output.accept(PARKING_BARRIER);
                output.accept(TICKET_DISPENSER);
                output.accept(PAYMENT_STATION);
                output.accept(EXIT_STATION);
                output.accept(PARKING_WRENCH);
            })
            .build();

    private ModContent() {
    }

    private static BlockBehaviour.Properties machine(MapColor color) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .strength(3.0f, 6.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.METAL)
                .noOcclusion()
                .pushReaction(PushReaction.BLOCK);
    }

    public static void register(Platform platform) {
        blockWithItem(platform, "parking_barrier", PARKING_BARRIER);
        blockWithItem(platform, "ticket_dispenser", TICKET_DISPENSER);
        blockWithItem(platform, "payment_station", PAYMENT_STATION);
        blockWithItem(platform, "exit_station", EXIT_STATION);
        // The arm is placed by the barrier itself, so it has no item.
        platform.register(BuiltInRegistries.BLOCK, "parking_barrier_arm", PARKING_BARRIER_ARM);
        platform.register(BuiltInRegistries.ITEM, "parking_ticket", PARKING_TICKET);
        platform.register(BuiltInRegistries.ITEM, "parking_wrench", PARKING_WRENCH);

        platform.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, "parking_barrier", BARRIER_ENTITY);
        platform.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, "payment_station", PAYMENT_ENTITY);
        platform.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, "ticket_dispenser", DISPENSER_ENTITY);
        platform.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, "exit_station", EXIT_ENTITY);

        platform.register(BuiltInRegistries.MENU, "payment_station", PAYMENT_MENU);
        platform.register(BuiltInRegistries.MENU, "wrench", WRENCH_MENU);
        platform.register(BuiltInRegistries.CREATIVE_MODE_TAB, "main", TAB);
    }

    private static void blockWithItem(Platform platform, String name, Block block) {
        platform.register(BuiltInRegistries.BLOCK, name, block);
        platform.register(BuiltInRegistries.ITEM, name, new BlockItem(block, new Item.Properties()));
    }
}
