package com.hbm.port.machine.satellite;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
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
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the satellite and radar slice.
 *
 * <p>Blocks, from {@code ModBlocks}: {@code machine_radar} (hardness 5, resistance 10, material
 * iron, {@code machine_radar} texture), {@code machine_radar_large} ({@code block_steel}),
 * {@code radar_screen} ({@code block_steel}), {@code sat_dock} ({@code sat_dock} texture) and
 * {@code machine_satlinker} (top/side textures). The invisible {@code satellite_part} carries no
 * item and no loot table. Every machine uses {@code requiresCorrectToolForDrops} and is listed in
 * the slice-local pickaxe tag {@code hbm:satellite_mineable}; the merge step appends
 * {@code #hbm:satellite_mineable} to {@code minecraft:mineable/pickaxe} (documented in
 * {@code merge/satellite/NOTES.md}).</p>
 *
 * <p>Items, from {@code ModItems}: the sixteen {@code EnumSatType} values as
 * {@code satellite_<name>} (the port has no metadata items), the original {@code sat_chip},
 * {@code sat_relay}, {@code sat_coord}, {@code sat_designator}, {@code radar_linker} and the eight
 * legacy satellite chips. All are stack size 1. Block items keep the block ids.</p>
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited: this class self-registers from
 * {@code FMLConstructModEvent} (see {@link #onConstruct}) and also exposes the required
 * {@link #register(IEventBus)} entry point; the guard makes a second call harmless.</p>
 */
public final class SatelliteRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    public static final Map<SatelliteType, RegistryObject<Item>> SATELLITE_ITEMS = new EnumMap<>(SatelliteType.class);
    private static final List<RegistryObject<Item>> CREATIVE_SATELLITES = new ArrayList<>();

    static {
        for (SatelliteType type : SatelliteType.values()) {
            RegistryObject<Item> item = ITEMS.register(type.id(), () -> new SatelliteItem(type, new Item.Properties()));
            SATELLITE_ITEMS.put(type, item);
            CREATIVE_SATELLITES.add(item);
        }
    }

    /** {@code ModItems.sat_chip}: the ID chip the dock and the linker accept. */
    public static final RegistryObject<Item> SAT_CHIP = ITEMS.register("sat_chip", () -> new ChipItem(new Item.Properties()));
    /** {@code ModItems.sat_relay}: Satellite Radar Relay, plain frequency chip. */
    public static final RegistryObject<Item> SAT_RELAY = ITEMS.register("sat_relay", () -> new ChipItem(new Item.Properties()));
    /** {@code ModItems.sat_coord}: opens the coordinate screen. */
    public static final RegistryObject<Item> SAT_COORD = ITEMS.register("sat_coord", () -> new SatCoordItem(new Item.Properties()));
    /** {@code ModItems.sat_designator}: 300 block ray trace coordinate action. */
    public static final RegistryObject<Item> SAT_DESIGNATOR = ITEMS.register("sat_designator", () -> new SatDesignatorItem(new Item.Properties()));
    /** {@code ModItems.radar_linker}: stores a radar screen position. */
    public static final RegistryObject<Item> RADAR_LINKER = ITEMS.register("radar_linker", () -> new RadarLinkerItem(new Item.Properties()));

    /** {@code ModItems.sat_mapper}: legacy surface mapping satellite. */
    public static final RegistryObject<Item> SAT_MAPPER = ITEMS.register("sat_mapper", () -> new ChipItem(new Item.Properties(), "satchip.mapper"));
    /** {@code ModItems.sat_scanner}: legacy depth scanning satellite. */
    public static final RegistryObject<Item> SAT_SCANNER = ITEMS.register("sat_scanner", () -> new ChipItem(new Item.Properties(), "satchip.scanner"));
    /** {@code ModItems.sat_radar}: legacy radar survey satellite. */
    public static final RegistryObject<Item> SAT_RADAR = ITEMS.register("sat_radar", () -> new ChipItem(new Item.Properties(), "satchip.radar"));
    /** {@code ModItems.sat_laser}: legacy orbital death ray. */
    public static final RegistryObject<Item> SAT_LASER = ITEMS.register("sat_laser", () -> new ChipItem(new Item.Properties(), "satchip.laser"));
    /** {@code ModItems.sat_foeq}: legacy Duna probe. */
    public static final RegistryObject<Item> SAT_FOEQ = ITEMS.register("sat_foeq", () -> new ChipItem(new Item.Properties(), "satchip.foeq"));
    /** {@code ModItems.sat_resonator}: legacy xenium resonator. */
    public static final RegistryObject<Item> SAT_RESONATOR = ITEMS.register("sat_resonator", () -> new ChipItem(new Item.Properties(), "satchip.resonator"));
    /** {@code ModItems.sat_miner}: legacy asteroid miner. */
    public static final RegistryObject<Item> SAT_MINER = ITEMS.register("sat_miner", () -> new ChipItem(new Item.Properties(), "satchip.miner"));
    /** {@code ModItems.sat_lunar_miner}: legacy lunar miner. */
    public static final RegistryObject<Item> SAT_LUNAR_MINER = ITEMS.register("sat_lunar_miner", () -> new ChipItem(new Item.Properties(), "satchip.lunar_miner"));
    /** {@code ModItems.sat_gerald}: the joke satellite item, launch id 8. */
    public static final RegistryObject<Item> SAT_GERALD = ITEMS.register("sat_gerald", () -> new ChipItem(new Item.Properties(), "satchip.gerald.desc"));

    /** {@code ModBlocks.machine_radar}: iron, 5 / 10, machine_radar texture. */
    public static final RegistryObject<Block> MACHINE_RADAR = BLOCKS.register("machine_radar",
            () -> new RadarBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** {@code ModBlocks.machine_radar_large}: iron, 5 / 10, block_steel, 3 x 3 x 5. */
    public static final RegistryObject<Block> MACHINE_RADAR_LARGE = BLOCKS.register("machine_radar_large",
            () -> new SatelliteMultiblockBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops(), SatelliteMultiblockBlock.Shape.RADAR_LARGE));
    /** {@code ModBlocks.radar_screen}: iron, 5 / 10, block_steel, 2 x 2 x 1. */
    public static final RegistryObject<Block> RADAR_SCREEN = BLOCKS.register("radar_screen",
            () -> new SatelliteMultiblockBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops(), SatelliteMultiblockBlock.Shape.SCREEN));
    /** {@code ModBlocks.sat_dock}: iron, 5 / 10, sat_dock texture, 3 x 3 x 1. */
    public static final RegistryObject<Block> SAT_DOCK = BLOCKS.register("sat_dock",
            () -> new SatelliteMultiblockBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops(), SatelliteMultiblockBlock.Shape.DOCK));
    /** {@code ModBlocks.machine_satlinker}: iron, 5 / 10, top/side textures. */
    public static final RegistryObject<Block> MACHINE_SATLINKER = BLOCKS.register("machine_satlinker",
            () -> new SatLinkerBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** Every non-core cell of the three dummyable footprints; no item, no loot. */
    public static final RegistryObject<Block> SATELLITE_PART = BLOCKS.register("satellite_part",
            () -> new SatellitePartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> MACHINE_RADAR_ITEM = ITEMS.register("machine_radar",
            () -> new BlockItem(MACHINE_RADAR.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_RADAR_LARGE_ITEM = ITEMS.register("machine_radar_large",
            () -> new com.hbm.port.client.tesr.Render3BlockItem(MACHINE_RADAR_LARGE.get(), new Item.Properties()));
    public static final RegistryObject<Item> RADAR_SCREEN_ITEM = ITEMS.register("radar_screen",
            () -> new com.hbm.port.client.tesr.Render3BlockItem(RADAR_SCREEN.get(), new Item.Properties()));
    public static final RegistryObject<Item> SAT_DOCK_ITEM = ITEMS.register("sat_dock",
            () -> new BlockItem(SAT_DOCK.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_SATLINKER_ITEM = ITEMS.register("machine_satlinker",
            () -> new BlockItem(MACHINE_SATLINKER.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<RadarEntity>> RADAR_ENTITY = BLOCK_ENTITIES.register("machine_radar",
            () -> BlockEntityType.Builder.of(RadarEntity::new, MACHINE_RADAR.get()).build(null));
    public static final RegistryObject<BlockEntityType<RadarLargeEntity>> RADAR_LARGE_ENTITY = BLOCK_ENTITIES.register("machine_radar_large",
            () -> BlockEntityType.Builder.of(RadarLargeEntity::new, MACHINE_RADAR_LARGE.get()).build(null));
    public static final RegistryObject<BlockEntityType<RadarScreenEntity>> RADAR_SCREEN_ENTITY = BLOCK_ENTITIES.register("radar_screen",
            () -> BlockEntityType.Builder.of(RadarScreenEntity::new, RADAR_SCREEN.get()).build(null));
    public static final RegistryObject<BlockEntityType<SatDockEntity>> SAT_DOCK_ENTITY = BLOCK_ENTITIES.register("sat_dock",
            () -> BlockEntityType.Builder.of(SatDockEntity::new, SAT_DOCK.get()).build(null));
    public static final RegistryObject<BlockEntityType<SatLinkerEntity>> SAT_LINKER_ENTITY = BLOCK_ENTITIES.register("machine_satlinker",
            () -> BlockEntityType.Builder.of(SatLinkerEntity::new, MACHINE_SATLINKER.get()).build(null));
    public static final RegistryObject<BlockEntityType<SatellitePartEntity>> SATELLITE_PART_ENTITY = BLOCK_ENTITIES.register("satellite_part",
            () -> BlockEntityType.Builder.of(SatellitePartEntity::new, SATELLITE_PART.get()).build(null));

    public static final RegistryObject<MenuType<RadarMenu>> RADAR_MENU = MENUS.register("radar",
            () -> new MenuType<>(RadarMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<RadarViewMenu>> RADAR_VIEW_MENU = MENUS.register("radar_view",
            () -> IForgeMenuType.create((id, inventory, buffer) -> new RadarViewMenu(id, inventory, buffer)));
    public static final RegistryObject<MenuType<SatDockMenu>> SAT_DOCK_MENU = MENUS.register("sat_dock",
            () -> net.minecraftforge.common.extensions.IForgeMenuType.create((id, inventory, buffer) ->
                    new SatDockMenu(id, inventory, buffer)));
    public static final RegistryObject<MenuType<SatLinkerMenu>> SAT_LINKER_MENU = MENUS.register("machine_satlinker",
            () -> new MenuType<>(SatLinkerMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private SatelliteRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        SatelliteNetwork.register();
        SatelliteFxRegistration.register(modBus);
        modBus.addListener(SatelliteRegistration::addCreativeItems);
    }

    public static Item satellite(SatelliteType type) { return SATELLITE_ITEMS.get(type).get(); }

    public static List<Item> creativeSatellites() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : CREATIVE_SATELLITES) items.add(item.get());
        return items;
    }

    public static ResourceLocation id(String path) { return new ResourceLocation(HbmPort.MOD_ID, path); }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            CREATIVE_SATELLITES.forEach(event::accept);
            event.accept(SAT_CHIP);
            event.accept(SAT_RELAY);
            event.accept(SAT_COORD);
            event.accept(SAT_DESIGNATOR);
            event.accept(SAT_MAPPER);
            event.accept(SAT_SCANNER);
            event.accept(SAT_RADAR);
            event.accept(SAT_LASER);
            event.accept(SAT_FOEQ);
            event.accept(SAT_RESONATOR);
            event.accept(SAT_MINER);
            event.accept(SAT_LUNAR_MINER);
            event.accept(SAT_GERALD);
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(RADAR_LINKER);
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(MACHINE_RADAR_ITEM);
            event.accept(MACHINE_RADAR_LARGE_ITEM);
            event.accept(RADAR_SCREEN_ITEM);
            event.accept(SAT_DOCK_ITEM);
            event.accept(MACHINE_SATLINKER_ITEM);
        }
    }
}
