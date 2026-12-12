package com.hbm.port.machine.radutil;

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
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration for the radiation/logistics utilities: the decontamination shower
 * ({@code decon}), the power detector ({@code machine_detector}) and the waste-decay
 * radiation-powered engine ({@code machine_radgen}).
 *
 * <p>All three original blocks use {@code Material.iron}, hardness 5 and resistance 10; the same
 * properties, original ids and original {@code tile.*} name keys are kept. HbmPort is not edited by
 * this slice, so {@link RadUtilBootstrap} calls {@link #register(IEventBus)} from the mod
 * construction event. The call is idempotent, so a later explicit merge call is harmless.</p>
 */
public final class RadUtilRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.decon}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> DECON = BLOCKS.register("decon",
            () -> new DeconBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** {@code ModBlocks.machine_detector}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> MACHINE_DETECTOR = BLOCKS.register("machine_detector",
            () -> new PowerDetectorBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** {@code ModBlocks.machine_radgen}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> MACHINE_RADGEN = BLOCKS.register("machine_radgen",
            () -> new MachineRadGenBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> DECON_ITEM = ITEMS.register("decon", () -> new BlockItem(DECON.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_DETECTOR_ITEM = ITEMS.register("machine_detector", () -> new BlockItem(MACHINE_DETECTOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_RADGEN_ITEM = ITEMS.register("machine_radgen", () -> new BlockItem(MACHINE_RADGEN.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<DeconEntity>> DECON_ENTITY = BLOCK_ENTITIES.register("decon",
            () -> BlockEntityType.Builder.of(DeconEntity::new, DECON.get()).build(null));
    public static final RegistryObject<BlockEntityType<DetectorEntity>> DETECTOR_ENTITY = BLOCK_ENTITIES.register("machine_detector",
            () -> BlockEntityType.Builder.of(DetectorEntity::new, MACHINE_DETECTOR.get()).build(null));
    public static final RegistryObject<BlockEntityType<RadGenEntity>> RADGEN_ENTITY = BLOCK_ENTITIES.register("machine_radgen",
            () -> BlockEntityType.Builder.of(RadGenEntity::new, MACHINE_RADGEN.get()).build(null));

    public static final RegistryObject<MenuType<RadGenMenu>> RADGEN_MENU = MENUS.register("machine_radgen",
            () -> new MenuType<>(RadGenMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private RadUtilRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(RadUtilRegistration::addCreativeItems);
        modBus.addListener(RadUtilRegistration::clientSetup);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(DECON_ITEM);
            event.accept(MACHINE_DETECTOR_ITEM);
            event.accept(MACHINE_RADGEN_ITEM);
        }
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(RadUtilClient::registerScreen);
    }
}
