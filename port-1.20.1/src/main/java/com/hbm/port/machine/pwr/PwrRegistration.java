package com.hbm.port.machine.pwr;

import com.hbm.port.HbmPort;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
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
 * Registration of the PWR structural blocks and the controller, the original {@code ModBlocks}
 * entries {@code pwr_fuel} through {@code pwr_controller} plus the hidden assembled shell
 * {@code pwr_block}.
 *
 * <p>The original created all nine part blocks with {@code Material.iron}, hardness 5 and
 * resistance 10, the controller likewise and {@code pwr_block} with hardness 15. All are
 * pickaxe blocks and drop themselves; {@code pwr_block} has no item and no loot table. The
 * textures are the original {@code pwr_*} files.</p>
 *
 * <p>{@code HbmPort} is not edited by this slice. {@link PwrRegistrationHook} discovers the mod
 * bus during construction and calls {@link #register(IEventBus)} before the registry events; the
 * guard makes a later call from {@code HbmPort} harmless.</p>
 */
public final class PwrRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    public static final RegistryObject<Block> PWR_CASING = BLOCKS.register("pwr_casing", () -> new PwrBlock(metal(5F)));
    public static final RegistryObject<Block> PWR_FUEL = BLOCKS.register("pwr_fuel", () -> new PwrBlock(metal(5F)));
    public static final RegistryObject<Block> PWR_CONTROL = BLOCKS.register("pwr_control", () -> new PwrBlock(metal(5F)));
    public static final RegistryObject<Block> PWR_CHANNEL = BLOCKS.register("pwr_channel", () -> new PwrBlock(metal(5F)));
    public static final RegistryObject<Block> PWR_HEATEX = BLOCKS.register("pwr_heatex", () -> new PwrBlock(metal(5F)));
    public static final RegistryObject<Block> PWR_HEATSINK = BLOCKS.register("pwr_heatsink", () -> new PwrBlock(metal(5F)));
    public static final RegistryObject<Block> PWR_NEUTRON_SOURCE = BLOCKS.register("pwr_neutron_source", () -> new PwrBlock(metal(5F)));
    public static final RegistryObject<Block> PWR_REFLECTOR = BLOCKS.register("pwr_reflector", () -> new PwrBlock(metal(5F)));
    public static final RegistryObject<Block> PWR_PORT = BLOCKS.register("pwr_port", () -> new PwrBlock(metal(5F)));
    public static final RegistryObject<Block> PWR_CONTROLLER = BLOCKS.register("pwr_controller", () -> new PwrControllerBlock(metal(5F)));
    public static final RegistryObject<Block> PWR_BLOCK = BLOCKS.register("pwr_block",
            () -> new PwrShellBlock(BlockBehaviour.Properties.of().strength(15F, 10F).sound(SoundType.METAL)
                    .requiresCorrectToolForDrops().noLootTable()));

    public static final RegistryObject<Item> PWR_CASING_ITEM = item("pwr_casing", PWR_CASING);
    public static final RegistryObject<Item> PWR_FUEL_ITEM = item("pwr_fuel", PWR_FUEL);
    public static final RegistryObject<Item> PWR_CONTROL_ITEM = item("pwr_control", PWR_CONTROL);
    public static final RegistryObject<Item> PWR_CHANNEL_ITEM = item("pwr_channel", PWR_CHANNEL);
    public static final RegistryObject<Item> PWR_HEATEX_ITEM = item("pwr_heatex", PWR_HEATEX);
    public static final RegistryObject<Item> PWR_HEATSINK_ITEM = item("pwr_heatsink", PWR_HEATSINK);
    public static final RegistryObject<Item> PWR_NEUTRON_SOURCE_ITEM = item("pwr_neutron_source", PWR_NEUTRON_SOURCE);
    public static final RegistryObject<Item> PWR_REFLECTOR_ITEM = item("pwr_reflector", PWR_REFLECTOR);
    public static final RegistryObject<Item> PWR_PORT_ITEM = item("pwr_port", PWR_PORT);
    public static final RegistryObject<Item> PWR_CONTROLLER_ITEM = item("pwr_controller", PWR_CONTROLLER);

    public static final RegistryObject<BlockEntityType<PwrControllerEntity>> PWR_CONTROLLER_ENTITY =
            BLOCK_ENTITIES.register("pwr_controller", () -> BlockEntityType.Builder.of(PwrControllerEntity::new, PWR_CONTROLLER.get()).build(null));
    public static final RegistryObject<BlockEntityType<PwrShellEntity>> PWR_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("pwr_block", () -> BlockEntityType.Builder.of(PwrShellEntity::new, PWR_BLOCK.get()).build(null));

    public static final RegistryObject<MenuType<PwrMenu>> PWR_MENU =
            MENUS.register("pwr", () -> new MenuType<>(PwrMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private PwrRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(PwrRegistration::addCreativeItems);
    }

    private static RegistryObject<Item> item(String name, RegistryObject<Block> block) {
        return ITEMS.register(name, () -> new PwrBlockItem(block.get(), new Item.Properties()));
    }

    private static BlockBehaviour.Properties metal(float hardness) {
        return BlockBehaviour.Properties.of().strength(hardness, 10F).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.FUNCTIONAL_BLOCKS) return;
        event.accept(PWR_CASING_ITEM);
        event.accept(PWR_FUEL_ITEM);
        event.accept(PWR_CONTROL_ITEM);
        event.accept(PWR_CHANNEL_ITEM);
        event.accept(PWR_HEATEX_ITEM);
        event.accept(PWR_HEATSINK_ITEM);
        event.accept(PWR_NEUTRON_SOURCE_ITEM);
        event.accept(PWR_REFLECTOR_ITEM);
        event.accept(PWR_PORT_ITEM);
        event.accept(PWR_CONTROLLER_ITEM);
    }
}
