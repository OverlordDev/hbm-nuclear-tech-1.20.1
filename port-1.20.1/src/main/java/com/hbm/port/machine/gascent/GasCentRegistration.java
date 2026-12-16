package com.hbm.port.machine.gascent;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import com.hbm.port.client.tesr.Render3BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the gas centrifuge ({@code machine_gascent}) and its invisible column parts,
 * plus the {@code upgrade_gc_speed} item that gates the original high-speed HEUF6 stage.
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited by this slice, so
 * {@link GasCentModEvents} self-registers this module from the mod bus before the registry
 * events. {@link #register(IEventBus)} is idempotent, so the later explicit merge call is a
 * no-op.</p>
 */
public final class GasCentRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_gascent}: Material.iron, hardness 5, resistance 10, block_steel. */
    public static final RegistryObject<Block> MACHINE_GAS_CENT = BLOCKS.register("machine_gascent",
            () -> new GasCentBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .noOcclusion().requiresCorrectToolForDrops()));
    /** Invisible 1 x 3 column above the core; no loot and no item of its own. */
    public static final RegistryObject<Block> MACHINE_GAS_CENT_PART = BLOCKS.register("machine_gascent_part",
            () -> new GasCentPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> MACHINE_GAS_CENT_ITEM = ITEMS.register("machine_gascent",
            () -> new Render3BlockItem(MACHINE_GAS_CENT.get(), new Item.Properties()));
    /** {@code ModItems.upgrade_gc_speed}: {@code ItemMachineUpgrade}, stack size 1, SPECIAL type. */
    public static final RegistryObject<Item> UPGRADE_GC_SPEED = ITEMS.register("upgrade_gc_speed",
            () -> new com.hbm.port.machine.assembly.MachineUpgradeItem(new Item.Properties().stacksTo(1),
                    com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType.SPECIAL, 0));

    public static final RegistryObject<BlockEntityType<GasCentEntity>> MACHINE_GAS_CENT_ENTITY = BLOCK_ENTITIES.register("machine_gascent",
            () -> BlockEntityType.Builder.of(GasCentEntity::new, MACHINE_GAS_CENT.get()).build(null));
    public static final RegistryObject<BlockEntityType<GasCentPartEntity>> MACHINE_GAS_CENT_PART_ENTITY = BLOCK_ENTITIES.register("machine_gascent_part",
            () -> BlockEntityType.Builder.of(GasCentPartEntity::new, MACHINE_GAS_CENT_PART.get()).build(null));

    public static final RegistryObject<MenuType<GasCentMenu>> MACHINE_GAS_CENT_MENU = MENUS.register("gas_centrifuge",
            () -> new MenuType<>(GasCentMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private GasCentRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(GasCentRegistration::addCreativeItems);
        modBus.addListener(GasCentRegistration::clientSetup);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(MACHINE_GAS_CENT_ITEM);
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) event.accept(UPGRADE_GC_SPEED);
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(MACHINE_GAS_CENT_MENU.get(), GasCentScreen::new));
    }
}
