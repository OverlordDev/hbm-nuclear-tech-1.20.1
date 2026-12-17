package com.hbm.port.machine.fluidutil;

import com.hbm.port.HbmPort;
import com.hbm.port.client.tesr.Render4BlockItem;
import net.minecraft.client.gui.screens.MenuScreens;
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
 * Registration of the four fluid utility machines: the two groundwater pumps
 * ({@code pump_steam}, {@code pump_electric}) and the two compressors
 * ({@code machine_compressor}, {@code machine_compressor_compact}), plus the shared invisible
 * multiblock shell and the compressor menu.
 *
 * <p>Values from {@code ModBlocks}: the pumps are {@code Material.iron} with hardness 5 and
 * resistance 10 textured {@code block_copper} / {@code block_steel}; the compressors have
 * hardness 10 and resistance 20 textured {@code block_steel_machine}. All are mineable with a
 * pickaxe. {@link #register(IEventBus)} is idempotent so a merge that adds an explicit call from
 * {@code HbmPort} does not register anything twice.</p>
 */
public final class FluidUtilRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.pump_steam}: hardness 5, resistance 10, {@code block_copper}. */
    public static final RegistryObject<Block> PUMP_STEAM = BLOCKS.register("pump_steam",
            () -> new PumpBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops(), true));
    /** {@code ModBlocks.pump_electric}: hardness 5, resistance 10, {@code block_steel}. */
    public static final RegistryObject<Block> PUMP_ELECTRIC = BLOCKS.register("pump_electric",
            () -> new PumpBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops(), false));
    /** {@code ModBlocks.machine_compressor}: hardness 10, resistance 20, {@code block_steel_machine}. */
    public static final RegistryObject<Block> MACHINE_COMPRESSOR = BLOCKS.register("machine_compressor",
            () -> new CompressorBlock(BlockBehaviour.Properties.of().strength(10.0F, 20.0F)
                    .sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops(), false));
    /** {@code ModBlocks.machine_compressor_compact}: hardness 10, resistance 20. */
    public static final RegistryObject<Block> MACHINE_COMPRESSOR_COMPACT = BLOCKS.register("machine_compressor_compact",
            () -> new CompressorBlock(BlockBehaviour.Properties.of().strength(10.0F, 20.0F)
                    .sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops(), true));
    /** Shared invisible shell; the original dummy blocks are the machine block itself. */
    public static final RegistryObject<Block> FLUIDUTIL_PART = BLOCKS.register("fluidutil_part",
            () -> new FluidUtilPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> PUMP_STEAM_ITEM = ITEMS.register("pump_steam",
            () -> new com.hbm.port.client.tesr.Render3BlockItem(PUMP_STEAM.get(), new Item.Properties()));
    public static final RegistryObject<Item> PUMP_ELECTRIC_ITEM = ITEMS.register("pump_electric",
            () -> new com.hbm.port.client.tesr.Render3BlockItem(PUMP_ELECTRIC.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_COMPRESSOR_ITEM = ITEMS.register("machine_compressor",
            () -> new Render4BlockItem(MACHINE_COMPRESSOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_COMPRESSOR_COMPACT_ITEM = ITEMS.register("machine_compressor_compact",
            () -> new Render4BlockItem(MACHINE_COMPRESSOR_COMPACT.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<SteamPumpEntity>> PUMP_STEAM_ENTITY = BLOCK_ENTITIES.register("pump_steam",
            () -> BlockEntityType.Builder.of(SteamPumpEntity::new, PUMP_STEAM.get()).build(null));
    public static final RegistryObject<BlockEntityType<ElectricPumpEntity>> PUMP_ELECTRIC_ENTITY = BLOCK_ENTITIES.register("pump_electric",
            () -> BlockEntityType.Builder.of(ElectricPumpEntity::new, PUMP_ELECTRIC.get()).build(null));
    public static final RegistryObject<BlockEntityType<CompressorNormalEntity>> MACHINE_COMPRESSOR_ENTITY = BLOCK_ENTITIES.register("machine_compressor",
            () -> BlockEntityType.Builder.of(CompressorNormalEntity::new, MACHINE_COMPRESSOR.get()).build(null));
    public static final RegistryObject<BlockEntityType<CompressorCompactEntity>> MACHINE_COMPRESSOR_COMPACT_ENTITY = BLOCK_ENTITIES.register("machine_compressor_compact",
            () -> BlockEntityType.Builder.of(CompressorCompactEntity::new, MACHINE_COMPRESSOR_COMPACT.get()).build(null));
    public static final RegistryObject<BlockEntityType<FluidUtilPartEntity>> FLUIDUTIL_PART_ENTITY = BLOCK_ENTITIES.register("fluidutil_part",
            () -> BlockEntityType.Builder.of(FluidUtilPartEntity::new, FLUIDUTIL_PART.get()).build(null));

    /** The original {@code container.machineCompressor}, shared by both compressor blocks. */
    public static final RegistryObject<MenuType<CompressorMenu>> COMPRESSOR_MENU = MENUS.register("machine_compressor",
            () -> new MenuType<>(CompressorMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private FluidUtilRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(FluidUtilRegistration::addCreativeItems);
        modBus.addListener(FluidUtilRegistration::clientSetup);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(PUMP_STEAM_ITEM);
            event.accept(PUMP_ELECTRIC_ITEM);
            event.accept(MACHINE_COMPRESSOR_ITEM);
            event.accept(MACHINE_COMPRESSOR_COMPACT_ITEM);
        }
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(COMPRESSOR_MENU.get(), CompressorScreen::new));
    }
}
