package com.hbm.port.material;

import com.hbm.port.material.outgas.OutgasBlock;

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
 * Asbestos and mercury materials from ModItems/ModBlocks: ore_asbestos, ore_cinnebar,
 * block_asbestos, ingot_asbestos, powder_asbestos, cinnebar, ingot_mercury, nugget_mercury.
 * Ore/block outgassing is handled by OutgasBlock; carried-item hazards by ItemHazards.
 */
public final class MiscMaterials {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final Map<String, RegistryObject<Block>> BLOCK_MAP = new LinkedHashMap<>();
    private static final Map<String, RegistryObject<Item>> BLOCK_ITEM_MAP = new LinkedHashMap<>();

    static {
        for (String name : new String[]{"ingot_asbestos", "powder_asbestos", "cinnebar", "ingot_mercury", "nugget_mercury"}) {
            ITEM_MAP.put(name, ITEMS.register(name, () -> new Item(new Item.Properties())));
        }
        RegistryObject<Block> oreAsbestos = BLOCKS.register("ore_asbestos", () -> OutgasBlock.asbestos(BlockBehaviour.Properties.of()
                .strength(5.0F, 15.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
        BLOCK_MAP.put("ore_asbestos", oreAsbestos);
        BLOCK_ITEM_MAP.put("ore_asbestos", ITEMS.register("ore_asbestos", () -> new BlockItem(oreAsbestos.get(), new Item.Properties())));
        RegistryObject<Block> oreCinnebar = BLOCKS.register("ore_cinnebar", () -> new Block(BlockBehaviour.Properties.of()
                .strength(5.0F, 10.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
        BLOCK_MAP.put("ore_cinnebar", oreCinnebar);
        BLOCK_ITEM_MAP.put("ore_cinnebar", ITEMS.register("ore_cinnebar", () -> new BlockItem(oreCinnebar.get(), new Item.Properties())));
        RegistryObject<Block> blockAsbestos = BLOCKS.register("block_asbestos", () -> OutgasBlock.asbestos(BlockBehaviour.Properties.of()
                .strength(5.0F, 15.0F).sound(SoundType.WOOL).requiresCorrectToolForDrops()));
        BLOCK_MAP.put("block_asbestos", blockAsbestos);
        BLOCK_ITEM_MAP.put("block_asbestos", ITEMS.register("block_asbestos", () -> new BlockItem(blockAsbestos.get(), new Item.Properties())));
    }

    private MiscMaterials() { }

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
        modBus.addListener(MiscMaterials::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) ITEM_MAP.values().forEach(event::accept);
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) event.accept(BLOCK_ITEM_MAP.get("block_asbestos"));
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            event.accept(BLOCK_ITEM_MAP.get("ore_asbestos"));
            event.accept(BLOCK_ITEM_MAP.get("ore_cinnebar"));
        }
    }
}
