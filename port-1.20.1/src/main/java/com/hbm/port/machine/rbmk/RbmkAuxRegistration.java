package com.hbm.port.machine.rbmk;

import com.hbm.port.HbmPort;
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
 * Registration of the stage 2b RBMK auxiliary columns: boiler, cooler, heater, outgasser, storage,
 * autoloader and the two ReaSim steam ports. Every id is the original {@code ModBlocks} name and
 * every block keeps its original hardness/resistance and side texture; no recipes are registered
 * because the original recipes need components that are not ported yet.
 *
 * <p>The classes are registered from {@link RbmkRegistration#register(IEventBus)}, which
 * {@code HbmPort} already calls; the guard makes a second call harmless.</p>
 */
public final class RbmkAuxRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.rbmk_boiler}: Material.iron, hardness 3, resistance 30. */
    public static final RegistryObject<Block> RBMK_BOILER = BLOCKS.register("rbmk_boiler",
            () -> new RbmkAuxColumnBlock(column(), RbmkBoilerEntity::new));
    public static final RegistryObject<Block> RBMK_COOLER = BLOCKS.register("rbmk_cooler",
            () -> new RbmkColumnBlock(column(), RbmkCoolerEntity::new));
    public static final RegistryObject<Block> RBMK_HEATER = BLOCKS.register("rbmk_heater",
            () -> new RbmkAuxColumnBlock(column(), RbmkHeaterEntity::new));
    public static final RegistryObject<Block> RBMK_OUTGASSER = BLOCKS.register("rbmk_outgasser",
            () -> new RbmkAuxColumnBlock(column(), RbmkOutgasserEntity::new));
    public static final RegistryObject<Block> RBMK_STORAGE = BLOCKS.register("rbmk_storage",
            () -> new RbmkAuxColumnBlock(column(), RbmkStorageEntity::new));
    public static final RegistryObject<Block> RBMK_AUTOLOADER = BLOCKS.register("rbmk_autoloader",
            () -> new RbmkAutoloaderBlock(heavy()));
    public static final RegistryObject<Block> RBMK_STEAM_INLET = BLOCKS.register("rbmk_steam_inlet",
            () -> new RbmkSteamPortBlock(heavy(), RbmkSteamInletEntity::new));
    public static final RegistryObject<Block> RBMK_STEAM_OUTLET = BLOCKS.register("rbmk_steam_outlet",
            () -> new RbmkSteamPortBlock(heavy(), RbmkSteamOutletEntity::new));

    public static final RegistryObject<Item> RBMK_BOILER_ITEM = item("rbmk_boiler", RBMK_BOILER);
    public static final RegistryObject<Item> RBMK_COOLER_ITEM = item("rbmk_cooler", RBMK_COOLER);
    public static final RegistryObject<Item> RBMK_HEATER_ITEM = item("rbmk_heater", RBMK_HEATER);
    public static final RegistryObject<Item> RBMK_OUTGASSER_ITEM = item("rbmk_outgasser", RBMK_OUTGASSER);
    public static final RegistryObject<Item> RBMK_STORAGE_ITEM = item("rbmk_storage", RBMK_STORAGE);
    public static final RegistryObject<Item> RBMK_AUTOLOADER_ITEM = item("rbmk_autoloader", RBMK_AUTOLOADER);
    public static final RegistryObject<Item> RBMK_STEAM_INLET_ITEM = ITEMS.register("rbmk_steam_inlet",
            () -> new RbmkSteamPortItem(RBMK_STEAM_INLET.get(), new Item.Properties(), "block.hbm.rbmk_steam_inlet.desc"));
    public static final RegistryObject<Item> RBMK_STEAM_OUTLET_ITEM = ITEMS.register("rbmk_steam_outlet",
            () -> new RbmkSteamPortItem(RBMK_STEAM_OUTLET.get(), new Item.Properties(), "block.hbm.rbmk_steam_outlet.desc"));

    public static final RegistryObject<BlockEntityType<RbmkBoilerEntity>> RBMK_BOILER_ENTITY =
            BLOCK_ENTITIES.register("rbmk_boiler", () -> BlockEntityType.Builder.of(RbmkBoilerEntity::new, RBMK_BOILER.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkCoolerEntity>> RBMK_COOLER_ENTITY =
            BLOCK_ENTITIES.register("rbmk_cooler", () -> BlockEntityType.Builder.of(RbmkCoolerEntity::new, RBMK_COOLER.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkHeaterEntity>> RBMK_HEATER_ENTITY =
            BLOCK_ENTITIES.register("rbmk_heater", () -> BlockEntityType.Builder.of(RbmkHeaterEntity::new, RBMK_HEATER.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkOutgasserEntity>> RBMK_OUTGASSER_ENTITY =
            BLOCK_ENTITIES.register("rbmk_outgasser", () -> BlockEntityType.Builder.of(RbmkOutgasserEntity::new, RBMK_OUTGASSER.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkStorageEntity>> RBMK_STORAGE_ENTITY =
            BLOCK_ENTITIES.register("rbmk_storage", () -> BlockEntityType.Builder.of(RbmkStorageEntity::new, RBMK_STORAGE.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkAutoloaderEntity>> RBMK_AUTOLOADER_ENTITY =
            BLOCK_ENTITIES.register("rbmk_autoloader", () -> BlockEntityType.Builder.of(RbmkAutoloaderEntity::new, RBMK_AUTOLOADER.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkSteamInletEntity>> RBMK_STEAM_INLET_ENTITY =
            BLOCK_ENTITIES.register("rbmk_steam_inlet", () -> BlockEntityType.Builder.of(RbmkSteamInletEntity::new, RBMK_STEAM_INLET.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkSteamOutletEntity>> RBMK_STEAM_OUTLET_ENTITY =
            BLOCK_ENTITIES.register("rbmk_steam_outlet", () -> BlockEntityType.Builder.of(RbmkSteamOutletEntity::new, RBMK_STEAM_OUTLET.get()).build(null));

    public static final RegistryObject<MenuType<RbmkBoilerMenu>> RBMK_BOILER_MENU = MENUS.register("rbmk_boiler",
            () -> new MenuType<>(RbmkBoilerMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<RbmkHeaterMenu>> RBMK_HEATER_MENU = MENUS.register("rbmk_heater",
            () -> new MenuType<>(RbmkHeaterMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<RbmkOutgasserMenu>> RBMK_OUTGASSER_MENU = MENUS.register("rbmk_outgasser",
            () -> new MenuType<>(RbmkOutgasserMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<RbmkStorageMenu>> RBMK_STORAGE_MENU = MENUS.register("rbmk_storage",
            () -> new MenuType<>(RbmkStorageMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<RbmkAutoloaderMenu>> RBMK_AUTOLOADER_MENU = MENUS.register("rbmk_autoloader",
            () -> new MenuType<>(RbmkAutoloaderMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private RbmkAuxRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(RbmkAuxRegistration::addCreativeItems);
    }

    private static RegistryObject<Item> item(String name, RegistryObject<Block> block) {
        return ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    private static BlockBehaviour.Properties column() {
        return BlockBehaviour.Properties.of().strength(3F, 30F).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties heavy() {
        return BlockBehaviour.Properties.of().strength(50F, 60F).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.FUNCTIONAL_BLOCKS) return;
        event.accept(RBMK_BOILER_ITEM);
        event.accept(RBMK_COOLER_ITEM);
        event.accept(RBMK_HEATER_ITEM);
        event.accept(RBMK_OUTGASSER_ITEM);
        event.accept(RBMK_STORAGE_ITEM);
        event.accept(RBMK_AUTOLOADER_ITEM);
        event.accept(RBMK_STEAM_INLET_ITEM);
        event.accept(RBMK_STEAM_OUTLET_ITEM);
    }
}
