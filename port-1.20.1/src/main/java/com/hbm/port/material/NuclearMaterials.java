package com.hbm.port.material;

import com.hbm.port.material.outgas.OutgasBlock;

import com.hbm.port.HbmPort;
import com.hbm.port.radiation.source.HazardBlock;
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
 * Uranium, thorium, plutonium and decay-chain materials from ModItems/ModBlocks.
 * The storage and fuel blocks use {@link HazardBlock}, which ports the chunk radiation of
 * {@code BlockHazard}; item-in-inventory hazards, heat and radon from ore_uranium are not ported.
 * The blocks and items otherwise keep the original ids, textures, hardness, resistance, light
 * level and recipes.
 *
 * <p>The nuclear waste items are registered by {@code WasteRegistration}, chained from
 * {@link #register(IEventBus)} because they complete the same decay chain.</p>
 */
public final class NuclearMaterials {
    public static final String[] INGOTS = {
            "uranium", "th232", "u233", "u235", "u238", "plutonium", "pu238", "pu239", "pu240", "pu241",
            "am241", "neptunium", "polonium", "ra226", "technetium",
            "uranium_fuel", "thorium_fuel", "plutonium_fuel", "mox_fuel"};
    public static final String[] POWDERS = {"uranium", "thorium", "plutonium", "neptunium", "polonium", "ra226"};
    /** Isotope and mixed-oxide materials that only have ingot/nugget/billet forms in the original. */
    public static final String[] EXTENDED = {"am242", "pu_mix", "am_mix", "co60", "sr90"};
    public static final String[] BLOCKS = {
            "uranium", "thorium", "u233", "u235", "u238", "plutonium", "pu238", "pu239", "pu240",
            "neptunium", "polonium", "ra226", "pu_mix",
            "uranium_fuel", "thorium_fuel", "plutonium_fuel", "mox_fuel"};
    public static final String[] ORES = {"uranium", "thorium"};

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<Block> BLOCKS_REG = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final Map<String, RegistryObject<Block>> BLOCK_MAP = new LinkedHashMap<>();
    private static final Map<String, RegistryObject<Item>> BLOCK_ITEM_MAP = new LinkedHashMap<>();

    static {
        for (String material : INGOTS) {
            String name = "ingot_" + material;
            ITEM_MAP.put(name, ITEMS.register(name, () -> new Item(new Item.Properties())));
            String nugget = "nugget_" + material;
            ITEM_MAP.put(nugget, ITEMS.register(nugget, () -> new Item(new Item.Properties())));
            String billet = "billet_" + material;
            ITEM_MAP.put(billet, ITEMS.register(billet, () -> new Item(new Item.Properties())));
        }
        for (String material : EXTENDED) {
            ITEM_MAP.put("ingot_" + material, ITEMS.register("ingot_" + material, () -> new Item(new Item.Properties())));
            ITEM_MAP.put("nugget_" + material, ITEMS.register("nugget_" + material, () -> new Item(new Item.Properties())));
            ITEM_MAP.put("billet_" + material, ITEMS.register("billet_" + material, () -> new Item(new Item.Properties())));
        }
        for (String material : POWDERS) {
            String name = "powder_" + material;
            ITEM_MAP.put(name, ITEMS.register(name, () -> new Item(new Item.Properties())));
        }
        for (String material : BLOCKS) {
            String name = "block_" + material;
            float resistance = material.equals("neptunium") ? 60.0F : material.equals("ra226") ? 10.0F : 50.0F;
            RegistryObject<Block> block = BLOCKS_REG.register(name, () -> {
                BlockBehaviour.Properties props = BlockBehaviour.Properties.of().strength(5.0F, resistance)
                        .sound(SoundType.METAL).requiresCorrectToolForDrops();
                if (material.equals("pu238")) props.lightLevel(state -> 5);
                return new HazardBlock(props);
            });
            BLOCK_MAP.put(name, block);
            BLOCK_ITEM_MAP.put(name, ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        }
        for (String material : ORES) {
            String name = "ore_" + material;
            BlockBehaviour.Properties oreProps = BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F).sound(SoundType.STONE).requiresCorrectToolForDrops();
            // ModBlocks.ore_uranium is a BlockOutgas (radon); ore_thorium is a plain ore.
            RegistryObject<Block> block = BLOCKS_REG.register(name, () -> material.equals("uranium")
                    ? OutgasBlock.radon(oreProps) : new Block(oreProps));
            BLOCK_MAP.put(name, block);
            BLOCK_ITEM_MAP.put(name, ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        }
    }

    private NuclearMaterials() { }

    public static Item item(String name) {
        RegistryObject<Item> item = ITEM_MAP.get(name);
        return item == null ? null : item.get();
    }

    public static Block block(String name) {
        RegistryObject<Block> block = BLOCK_MAP.get(name);
        return block == null ? null : block.get();
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        BLOCKS_REG.register(modBus);
        modBus.addListener(NuclearMaterials::addCreativeItems);
        // The nuclear waste slice ends this decay chain; chained here until HbmPort calls it directly.
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            ITEM_MAP.values().forEach(event::accept);
        }
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            for (String material : BLOCKS) event.accept(BLOCK_ITEM_MAP.get("block_" + material));
        }
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            for (String material : ORES) event.accept(BLOCK_ITEM_MAP.get("ore_" + material));
        }
    }
}
