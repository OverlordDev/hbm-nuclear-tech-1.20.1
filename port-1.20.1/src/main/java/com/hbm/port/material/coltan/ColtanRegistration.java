package com.hbm.port.material.coltan;

import com.hbm.port.HbmPort;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Coltan chain content from {@code ModItems}/{@code ModBlocks}: the five items
 * {@code fragment_coltan}, {@code powder_coltan}, {@code powder_coltan_ore}, {@code gem_tantalium}
 * and the generic {@code dust}, plus {@code ore_coltan} and {@code block_coltan}.
 *
 * <p>Properties are the original ones. The items are plain {@code Item}s because 1.7.10 only used
 * {@code Item}/{@code ItemCustomLore} without behaviour; the generic dust keeps the original
 * {@code ItemCustomLore} name and texture. The ore is hardness 15 / resistance 10 with the stone
 * sound, the metal block hardness 5 / resistance 50 with the metal sound, both needing the right
 * tool. {@code block_coltan} is a {@code BlockBeaconable} in the original, which becomes the vanilla
 * beacon-base block tag entry in 1.20.1. The ore drops are a loot table (fragment, one per ore,
 * fortune and silk touch included), so no custom block class is needed.</p>
 *
 * <p>HbmPort calls {@link #register(IEventBus)}.</p>
 */
public final class ColtanRegistration {
    /** ModItems entries: ore fragment, purified tantalite, crushed coltan, tantalum polycrystal, dust. */
    public static final String[] ITEM_NAMES = {
            "fragment_coltan", "powder_coltan", "powder_coltan_ore", "gem_tantalium", "dust"};
    /** ModBlocks entries: the ore and the metal block. */
    public static final String[] BLOCK_NAMES = {"ore_coltan", "block_coltan"};

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final Map<String, RegistryObject<Block>> BLOCK_MAP = new LinkedHashMap<>();
    private static final Map<String, RegistryObject<Item>> BLOCK_ITEM_MAP = new LinkedHashMap<>();
    private static final DeferredRegister<net.minecraft.world.level.levelgen.feature.Feature<?>> FEATURES =
            DeferredRegister.create(ForgeRegistries.FEATURES, HbmPort.MOD_ID);
    public static final RegistryObject<net.minecraft.world.level.levelgen.feature.Feature<?>> DEPOSIT_FEATURE = FEATURES.register("coltan_deposit",
            () -> new ColtanDeposit(net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC));
    public static final RegistryObject<Item> COLTAN_TOOL = ITEMS.register("coltan_tool", ColtanCompassItem::new);
    private static boolean registered;

    static {
        for (String name : ITEM_NAMES) {
            ITEM_MAP.put(name, ITEMS.register(name, () -> new Item(new Item.Properties())));
        }
        // ModBlocks.ore_coltan: BlockOre(Material.rock), hardness 15, resistance 10.
        RegistryObject<Block> ore = BLOCKS.register("ore_coltan", () -> new Block(BlockBehaviour.Properties.of()
                .strength(15.0F, 10.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
        BLOCK_MAP.put("ore_coltan", ore);
        BLOCK_ITEM_MAP.put("ore_coltan", ITEMS.register("ore_coltan", () -> new BlockItem(ore.get(), new Item.Properties())));
        // ModBlocks.block_coltan: BlockBeaconable(Material.iron), hardness 5, resistance 50.
        RegistryObject<Block> block = BLOCKS.register("block_coltan", () -> new Block(BlockBehaviour.Properties.of()
                .strength(5.0F, 50.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
        BLOCK_MAP.put("block_coltan", block);
        BLOCK_ITEM_MAP.put("block_coltan", ITEMS.register("block_coltan", () -> new BlockItem(block.get(), new Item.Properties())));
    }

    public ColtanRegistration() { }

    /** Registers both deferred registers and the creative-tab listener. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        FEATURES.register(modBus);
        modBus.addListener(ColtanRegistration::addCreativeItems);
    }

    public static Item item(String name) {
        RegistryObject<Item> item = ITEM_MAP.get(name);
        if (item == null) item = BLOCK_ITEM_MAP.get(name);
        return item == null ? null : item.get();
    }

    public static Block block(String name) {
        RegistryObject<Block> block = BLOCK_MAP.get(name);
        return block == null ? null : block.get();
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) ITEM_MAP.values().forEach(event::accept);
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(COLTAN_TOOL.get());
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) event.accept(BLOCK_ITEM_MAP.get("ore_coltan"));
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) event.accept(BLOCK_ITEM_MAP.get("block_coltan"));
    }
}
