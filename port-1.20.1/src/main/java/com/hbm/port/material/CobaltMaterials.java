package com.hbm.port.material;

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

/** Cobalt ore, ingot, nugget, billet and powders from ModItems/ModBlocks/MineralRecipes. */
public final class CobaltMaterials {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final Map<String, RegistryObject<Block>> BLOCK_MAP = new LinkedHashMap<>();
    private static final Map<String, RegistryObject<Item>> BLOCK_ITEM_MAP = new LinkedHashMap<>();

    static {
        for (String name : new String[]{"ingot_cobalt", "nugget_cobalt", "billet_cobalt", "powder_cobalt", "powder_cobalt_tiny"}) {
            ITEM_MAP.put(name, ITEMS.register(name, () -> new Item(new Item.Properties())));
        }
        RegistryObject<Block> ore = BLOCKS.register("ore_cobalt", () -> new Block(BlockBehaviour.Properties.of()
                .strength(5.0F, 10.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
        BLOCK_MAP.put("ore_cobalt", ore);
        BLOCK_ITEM_MAP.put("ore_cobalt", ITEMS.register("ore_cobalt", () -> new BlockItem(ore.get(), new Item.Properties())));
        RegistryObject<Block> block = BLOCKS.register("block_cobalt", () -> new Block(BlockBehaviour.Properties.of()
                .strength(5.0F, 50.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
        BLOCK_MAP.put("block_cobalt", block);
        BLOCK_ITEM_MAP.put("block_cobalt", ITEMS.register("block_cobalt", () -> new BlockItem(block.get(), new Item.Properties())));
    }

    private CobaltMaterials() { }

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
        BLOCKS.register(modBus);
        modBus.addListener(CobaltMaterials::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) ITEM_MAP.values().forEach(event::accept);
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) event.accept(BLOCK_ITEM_MAP.get("block_cobalt"));
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) event.accept(BLOCK_ITEM_MAP.get("ore_cobalt"));
    }
}
