package com.hbm.port.material.ore;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The 1.7.10 ore blocks that were still missing from the port and whose drop item exists.
 *
 * <p>The set is taken from {@code ModBlocks} ({@code BlockOre}, {@code BlockOutgas},
 * {@code BlockGeneric}) and {@code HbmWorldGen}. The schist ores replace {@code stone_gneiss}
 * (which the port already has as a decorative block), the scorched uranium ores are the
 * explosion conversion products and never generated in the original, so only the five schist ores
 * ship a configured/placed feature. Hardness, resistance, drop, smelting output and experience are
 * copied from the original entry; every ore keeps {@code Material.rock}, sound type stone and the
 * original harvest level 0 (no {@code setHarvestLevel} call, so any pickaxe is enough and the tool
 * tag only needs {@code minecraft:mineable/pickaxe}).</p>
 *
 * <p>See {@code merge/ores/NOTES.md} for the audit of every original ore block, including the ones
 * that stay absent because their drop item, host rock or rendering system is not ported.</p>
 */
public final class OreRegistration {
    /** Vanilla and ported items are addressed by their registry id; {@code "self"} is the ore block. */
    public static final List<OreDefinition> ORES = List.of(
            // Explosion conversion products (ExplosionNukeGeneric / RadBlock), no worldgen in the original.
            new OreDefinition("ore_uranium_scorched", "self", 1, 1, 5.0F, 10.0F, "uranium",
                    "", "", 0, 0, 0, 0, "hbm:ingot_uranium", 6.0F),
            new OreDefinition("ore_nether_uranium_scorched", "self", 1, 1, 0.4F, 10.0F, "uranium",
                    "", "", 0, 0, 0, 0, "hbm:ingot_uranium", 12.0F),
            new OreDefinition("ore_gneiss_uranium_scorched", "self", 1, 1, 1.5F, 10.0F, "uranium",
                    "", "", 0, 0, 0, 0, "hbm:ingot_uranium", 12.0F),
            // Schist stratum ores: HbmWorldGen generatesOre(..., veins, 6, 30, 10, ..., stone_gneiss).
            new OreDefinition("ore_gneiss_iron", "self", 1, 1, 1.5F, 10.0F, "",
                    "overworld", "hbm:stone_gneiss", 25, 6, 30, 39, "minecraft:iron_ingot", 5.0F),
            new OreDefinition("ore_gneiss_gold", "self", 1, 1, 1.5F, 10.0F, "",
                    "overworld", "hbm:stone_gneiss", 10, 6, 30, 39, "minecraft:gold_ingot", 5.0F),
            new OreDefinition("ore_gneiss_uranium", "self", 1, 1, 1.5F, 10.0F, "uranium",
                    "overworld", "hbm:stone_gneiss", 21, 6, 30, 39, "hbm:ingot_uranium", 12.0F),
            new OreDefinition("ore_gneiss_copper", "self", 1, 1, 1.5F, 10.0F, "",
                    "overworld", "hbm:stone_gneiss", 36, 6, 30, 39, "hbm:ingot_copper", 5.0F),
            new OreDefinition("ore_gneiss_asbestos", "hbm:ingot_asbestos", 1, 1, 1.5F, 10.0F, "",
                    "overworld", "hbm:stone_gneiss", 6, 6, 30, 39, "", 0.0F));

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Block>> BLOCK_MAP = new LinkedHashMap<>();
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static boolean registered;

    static {
        for (OreDefinition ore : ORES) {
            RegistryObject<Block> block = BLOCKS.register(ore.id(), () -> new Block(BlockBehaviour.Properties.of()
                    .strength(ore.hardness(), ore.resistance()).sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()));
            BLOCK_MAP.put(ore.id(), block);
            ITEM_MAP.put(ore.id(), ITEMS.register(ore.id(),
                    () -> new BlockItem(block.get(), new Item.Properties())));
        }
    }

    private OreRegistration() { }

    public static Block block(String id) {
        RegistryObject<Block> block = BLOCK_MAP.get(id);
        return block == null ? null : block.get();
    }

    public static Item item(String id) {
        RegistryObject<Item> item = ITEM_MAP.get(id);
        return item == null ? null : item.get();
    }

    /** Every ore that ships world generation, in manifest order. */
    public static List<OreDefinition> worldgenOres() {
        List<OreDefinition> result = new ArrayList<>();
        for (OreDefinition ore : ORES) {
            if (ore.hasWorldgen()) result.add(ore);
        }
        return result;
    }

    /** Registers the ore blocks and their block items. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(OreRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) ITEM_MAP.values().forEach(event::accept);
    }

    /**
     * {@code HbmPort} is owned by the merge step, so the slice registers itself from
     * {@link FMLConstructModEvent}, which fires after mod construction and before the registry
     * events. The {@link #register(IEventBus)} guard keeps a later explicit call harmless.
     */
    @Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class AutoRegistration {
        @SubscribeEvent
        public static void onConstruct(FMLConstructModEvent event) {
            register(FMLJavaModLoadingContext.get().getModEventBus());
        }

        private AutoRegistration() { }
    }
}
