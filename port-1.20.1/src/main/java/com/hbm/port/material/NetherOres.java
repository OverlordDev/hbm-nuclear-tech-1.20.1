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

/** Nether ores from ModBlocks/HbmWorldGen: uranium, plutonium, tungsten, sulfur and cobalt. */
public final class NetherOres {
    public static final String[] ORES = {"uranium", "plutonium", "tungsten", "sulfur", "cobalt"};
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Block>> BLOCK_MAP = new LinkedHashMap<>();
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();

    static {
        for (String ore : ORES) {
            String name = "ore_nether_" + ore;
            BlockBehaviour.Properties oreProps = BlockBehaviour.Properties.of()
                    .strength(0.4F, 10.0F).sound(SoundType.NETHER_ORE).requiresCorrectToolForDrops();
            // ModBlocks.ore_nether_uranium is a BlockOutgas (radon).
            RegistryObject<Block> block = BLOCKS.register(name, () -> ore.equals("uranium")
                    ? OutgasBlock.radon(oreProps) : new Block(oreProps));
            BLOCK_MAP.put(name, block);
            ITEM_MAP.put(name, ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        }
    }

    private NetherOres() { }

    public static Block block(String ore) {
        RegistryObject<Block> block = BLOCK_MAP.get("ore_nether_" + ore);
        return block == null ? null : block.get();
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(NetherOres::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) ITEM_MAP.values().forEach(event::accept);
    }
}
