package com.hbm.port.machine.battery;

import com.hbm.port.client.tesr.Render2BlockItem;
import com.hbm.port.HbmPort;
import com.hbm.port.item.battery.ItemBattery;
import com.hbm.port.item.battery.ItemBatteryCreative;
import com.hbm.port.item.battery.ItemBatterySc;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the battery/energy-storage slice.
 *
 * <p>Blocks (ids and values from {@code ModBlocks}):
 * {@code machine_battery} 1,000,000 HE, {@code machine_battery_potato} 10,000,
 * {@code machine_lithium_battery} 50,000,000, {@code machine_schrabidium_battery}
 * 25,000,000,000, {@code machine_dineutronium_battery} 1,000,000,000,000 - all Material.iron,
 * hardness 5, resistance 10 - plus the three dummyable machines
 * {@code machine_battery_socket}, {@code machine_battery_redd} and {@code machine_bat9000}
 * (Material.iron, 5/10, {@code block_steel} texture) and the shared {@code battery_part} steel
 * shell (no item, no loot).</p>
 *
 * <p>Items: the original battery items this slice needs for the socket, at their original values -
 * {@code battery_potato} (1000 / 0 / 100), {@code battery_creative},
 * {@code cube_power} (10^18 / 10^15 / 10^15) and the ten
 * {@code battery_sc} self-charging variants (0..2500 HE). {@code battery_pack},
 * {@code battery_potatos}, {@code memory} and {@code hev_battery} are not part of this task; see
 * {@code merge/batteries/NOTES.md}.</p>
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: {@link BatteryAutoRegistration} calls
 * {@link #register(IEventBus)} from {@code FMLConstructModEvent}, and the guard makes an explicit
 * call from the merge harmless.</p>
 */
public final class BatteryRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /// BLOCKS ///
    /** {@code ModBlocks.machine_battery}: 1,000,000 HE. */
    public static final RegistryObject<Block> MACHINE_BATTERY = battery("machine_battery", 1_000_000L);
    /** {@code ModBlocks.machine_battery_potato}: 10,000 HE. */
    public static final RegistryObject<Block> MACHINE_BATTERY_POTATO = battery("machine_battery_potato", 10_000L);
    /** {@code ModBlocks.machine_lithium_battery}: 50,000,000 HE. */
    public static final RegistryObject<Block> MACHINE_LITHIUM_BATTERY = battery("machine_lithium_battery", 50_000_000L);
    /** {@code ModBlocks.machine_schrabidium_battery}: 25,000,000,000 HE (not in the task list, same class). */
    public static final RegistryObject<Block> MACHINE_SCHRABIDIUM_BATTERY = battery("machine_schrabidium_battery", 25_000_000_000L);
    /** {@code ModBlocks.machine_dineutronium_battery}: 1,000,000,000,000 HE. */
    public static final RegistryObject<Block> MACHINE_DINEUTRONIUM_BATTERY = battery("machine_dineutronium_battery", 1_000_000_000_000L);

    /** {@code ModBlocks.machine_battery_socket}: 2 x 2 x 2, block_steel, 5/10. */
    public static final RegistryObject<Block> MACHINE_BATTERY_SOCKET = BLOCKS.register("machine_battery_socket",
            () -> new BatterySocketBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** {@code ModBlocks.machine_battery_redd}: 9 x 5 x 10, block_steel, 5/10. */
    public static final RegistryObject<Block> MACHINE_BATTERY_REDD = BLOCKS.register("machine_battery_redd",
            () -> new BatteryReddBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** {@code ModBlocks.machine_bat9000}: 5 x 5 x 3 plus wings, block_steel, 5/10. */
    public static final RegistryObject<Block> MACHINE_BAT9000 = BLOCKS.register("machine_bat9000",
            () -> new BatteryTankBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** Invisible shell of the three dummyable machines; no item and no loot of its own. */
    public static final RegistryObject<Block> BATTERY_PART = BLOCKS.register("battery_part",
            () -> new BatteryPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).noLootTable().requiresCorrectToolForDrops()));

    /// ITEMS ///
    public static final RegistryObject<Item> MACHINE_BATTERY_ITEM = ITEMS.register("machine_battery",
            () -> new BatteryBlock.Item(MACHINE_BATTERY.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_BATTERY_POTATO_ITEM = ITEMS.register("machine_battery_potato",
            () -> new BatteryBlock.Item(MACHINE_BATTERY_POTATO.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_LITHIUM_BATTERY_ITEM = ITEMS.register("machine_lithium_battery",
            () -> new BatteryBlock.Item(MACHINE_LITHIUM_BATTERY.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_SCHRABIDIUM_BATTERY_ITEM = ITEMS.register("machine_schrabidium_battery",
            () -> new BatteryBlock.Item(MACHINE_SCHRABIDIUM_BATTERY.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_DINEUTRONIUM_BATTERY_ITEM = ITEMS.register("machine_dineutronium_battery",
            () -> new BatteryBlock.Item(MACHINE_DINEUTRONIUM_BATTERY.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_BATTERY_SOCKET_ITEM = ITEMS.register("machine_battery_socket",
            () -> new BatteryMultiblockItem(MACHINE_BATTERY_SOCKET.get(), new Item.Properties(),
                    "block.hbm.machine_battery_socket.desc"));
    public static final RegistryObject<Item> MACHINE_BATTERY_REDD_ITEM = ITEMS.register("machine_battery_redd",
            () -> new Render2BlockItem(MACHINE_BATTERY_REDD.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_BAT9000_ITEM = ITEMS.register("machine_bat9000",
            () -> new Render2BlockItem(MACHINE_BAT9000.get(), new Item.Properties()));

    /** {@code ModItems.battery_potato}: 1000 HE, charge 0, discharge 100. */
    public static final RegistryObject<Item> BATTERY_POTATO = ITEMS.register("battery_potato",
            () -> new ItemBattery(1_000L, 0L, 100L, new Item.Properties().stacksTo(1)));
    /** {@code ModItems.battery_creative}: charge and rates at {@code Long.MAX_VALUE}. */
    public static final RegistryObject<Item> BATTERY_CREATIVE = ITEMS.register("battery_creative",
            () -> new ItemBatteryCreative(new Item.Properties().stacksTo(1)));
    /** {@code ModItems.cube_power}: 1e18 HE, 1e15 charge and discharge. */
    public static final RegistryObject<Item> CUBE_POWER = ITEMS.register("cube_power",
            () -> new ItemBattery(1_000_000_000_000_000_000L, 1_000_000_000_000_000L, 1_000_000_000_000_000L,
                    new Item.Properties().stacksTo(1)));

    /** {@code ItemBatterySC.EnumBatterySC} in enum order. */
    public static final RegistryObject<Item> BATTERY_SC_EMPTY = sc("battery_sc_empty", 0L, true);
    public static final RegistryObject<Item> BATTERY_SC_WASTE = sc("battery_sc_waste", 150L, false);
    public static final RegistryObject<Item> BATTERY_SC_RA226 = sc("battery_sc_ra226", 200L, false);
    public static final RegistryObject<Item> BATTERY_SC_TC99 = sc("battery_sc_tc99", 500L, false);
    public static final RegistryObject<Item> BATTERY_SC_CO60 = sc("battery_sc_co60", 750L, false);
    public static final RegistryObject<Item> BATTERY_SC_PU238 = sc("battery_sc_pu238", 1_000L, false);
    public static final RegistryObject<Item> BATTERY_SC_PO210 = sc("battery_sc_po210", 1_250L, false);
    public static final RegistryObject<Item> BATTERY_SC_AU198 = sc("battery_sc_au198", 1_500L, false);
    public static final RegistryObject<Item> BATTERY_SC_PB209 = sc("battery_sc_pb209", 2_000L, false);
    public static final RegistryObject<Item> BATTERY_SC_AM241 = sc("battery_sc_am241", 2_500L, false);

    /// BLOCK ENTITIES ///
    public static final RegistryObject<BlockEntityType<BatteryEntity>> BATTERY_ENTITY = BLOCK_ENTITIES.register("machine_battery",
            () -> BlockEntityType.Builder.of(BatteryEntity::new, MACHINE_BATTERY.get(), MACHINE_BATTERY_POTATO.get(),
                    MACHINE_LITHIUM_BATTERY.get(), MACHINE_SCHRABIDIUM_BATTERY.get(), MACHINE_DINEUTRONIUM_BATTERY.get()).build(null));
    public static final RegistryObject<BlockEntityType<BatterySocketEntity>> BATTERY_SOCKET_ENTITY = BLOCK_ENTITIES.register("machine_battery_socket",
            () -> BlockEntityType.Builder.of(BatterySocketEntity::new, MACHINE_BATTERY_SOCKET.get()).build(null));
    public static final RegistryObject<BlockEntityType<BatteryReddEntity>> BATTERY_REDD_ENTITY = BLOCK_ENTITIES.register("machine_battery_redd",
            () -> BlockEntityType.Builder.of(BatteryReddEntity::new, MACHINE_BATTERY_REDD.get()).build(null));
    public static final RegistryObject<BlockEntityType<BatteryTankEntity>> BATTERY_TANK_ENTITY = BLOCK_ENTITIES.register("machine_bat9000",
            () -> BlockEntityType.Builder.of(BatteryTankEntity::new, MACHINE_BAT9000.get()).build(null));
    public static final RegistryObject<BlockEntityType<BatteryPartEntity>> BATTERY_PART_ENTITY = BLOCK_ENTITIES.register("battery_part",
            () -> BlockEntityType.Builder.of(BatteryPartEntity::new, BATTERY_PART.get()).build(null));

    /// MENUS ///
    public static final RegistryObject<MenuType<BatteryMenu>> BATTERY_MENU = MENUS.register("battery",
            () -> new MenuType<>(BatteryMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<BatterySocketMenu>> BATTERY_SOCKET_MENU = MENUS.register("battery_socket",
            () -> new MenuType<>(BatterySocketMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<BatteryReddMenu>> BATTERY_REDD_MENU = MENUS.register("battery_redd",
            () -> new MenuType<>(BatteryReddMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<BatteryTankMenu>> BATTERY_TANK_MENU = MENUS.register("battery_tank",
            () -> new MenuType<>(BatteryTankMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private BatteryRegistration() { }

    private static RegistryObject<Block> battery(String id, long capacity) {
        return BLOCKS.register(id, () -> new BatteryBlock(capacity, BlockBehaviour.Properties.of()
                .strength(5.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    }

    private static RegistryObject<Item> sc(String id, long power, boolean empty) {
        return ITEMS.register(id, () -> new ItemBatterySc(power, empty, new Item.Properties().stacksTo(1)));
    }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(BatteryRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(MACHINE_BATTERY_ITEM);
            event.accept(MACHINE_BATTERY_POTATO_ITEM);
            event.accept(MACHINE_LITHIUM_BATTERY_ITEM);
            event.accept(MACHINE_SCHRABIDIUM_BATTERY_ITEM);
            event.accept(MACHINE_DINEUTRONIUM_BATTERY_ITEM);
            event.accept(MACHINE_BATTERY_SOCKET_ITEM);
            event.accept(MACHINE_BATTERY_REDD_ITEM);
            event.accept(MACHINE_BAT9000_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(BATTERY_POTATO);
            event.accept(BATTERY_CREATIVE);
            event.accept(CUBE_POWER);
            for (RegistryObject<Item> item : scItems()) event.accept(item);
        }
    }

    /** All self-charging batteries, empty first. */
    public static List<RegistryObject<Item>> scItems() {
        return List.of(BATTERY_SC_EMPTY, BATTERY_SC_WASTE, BATTERY_SC_RA226, BATTERY_SC_TC99, BATTERY_SC_CO60,
                BATTERY_SC_PU238, BATTERY_SC_PO210, BATTERY_SC_AU198, BATTERY_SC_PB209, BATTERY_SC_AM241);
    }

    /** The five single-block batteries, in registration order. */
    public static List<RegistryObject<Block>> batteries() {
        return List.of(MACHINE_BATTERY, MACHINE_BATTERY_POTATO, MACHINE_LITHIUM_BATTERY,
                MACHINE_SCHRABIDIUM_BATTERY, MACHINE_DINEUTRONIUM_BATTERY);
    }

    /** The three dummyable machines, in registration order. */
    public static List<RegistryObject<Block>> multiblocks() {
        return List.of(MACHINE_BATTERY_SOCKET, MACHINE_BATTERY_REDD, MACHINE_BAT9000);
    }

    public static List<RegistryObject<Item>> batteryItems() {
        List<RegistryObject<Item>> items = new ArrayList<>();
        items.add(BATTERY_POTATO);
        items.add(BATTERY_CREATIVE);
        items.add(CUBE_POWER);
        items.addAll(scItems());
        return items;
    }

    public static ResourceLocation id(String path) { return new ResourceLocation(HbmPort.MOD_ID, path); }
}
