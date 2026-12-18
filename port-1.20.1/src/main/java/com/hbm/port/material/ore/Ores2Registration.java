package com.hbm.port.material.ore;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;

/**
 * Second ore pass: the 1.7.10 {@code ore_*} blocks that were still missing and whose drop item
 * exists in the port.
 *
 * <p>Added blocks: the three schrabidium ores, australium, the two gneiss variants (lithium and gas
 * shale), the three depth ores (cinnebar, borax, nether neodymium), the five basalt variants and
 * the five meteor variants. The multi blocks ({@code ore_basalt}, {@code ore_meteor}) have no
 * metadata in 1.20, so they are flattened to the ids the original lang already used for the
 * subtypes ({@code tile.ore_basalt_sulfur}, {@code tile.ore_meteor.iron}); the flattening is the
 * only id deviation and is documented in {@code merge/ores2/NOTES.md}.</p>
 *
 * <p>Rare earth ({@code ore_rare}, {@code ore_gneiss_rare}) stays absent: its drop is
 * {@code chunk_ore} with {@code EnumChunkType.RARE}, and the port split that item into
 * {@code chunk_cryolite} only. {@code ore_alexandrite} stays absent because {@code gem_alexandrite}
 * is missing, and {@code ore_depth_zirconium} stays absent because {@code ZirconiumGameTests} pins
 * it out of the port. Everything else follows {@link Ore2Definition}.</p>
 *
 * <p>The slice is wired from {@link OreRegistration#register(IEventBus)}, which {@code HbmPort}
 * already calls, so the merge does not need another line. The guard makes a second call harmless.</p>
 */
public final class Ores2Registration {
    /** One original {@code DepthDeposit.generateCondition*} call; the host stratum is not ported. */
    public record DepthDepositDef(String ore, String dimension, String host, int chance, int size,
            double fill, int minY, int maxY) { }

    /** Every added ore, in registration order. */
    public static final List<Ore2Definition> ORES = List.of(
            // Schrabidium ores: drop themselves; the original only creates them with the nuclear explosion conversion.
            new Ore2Definition("ore_schrabidium", "self", 1, 1, 15.0F, 600.0F, "schrabidium",
                    "", "", 0, 0, 0, 0, 0, "hbm:ingot_schrabidium", 1, 128.0F, false),
            new Ore2Definition("ore_nether_schrabidium", "self", 1, 1, 15.0F, 600.0F, "schrabidium",
                    "", "", 0, 0, 0, 0, 0, "hbm:ingot_schrabidium", 1, 256.0F, false),
            new Ore2Definition("ore_gneiss_schrabidium", "self", 1, 1, 1.5F, 10.0F, "schrabidium",
                    "", "", 0, 0, 0, 0, 0, "hbm:ingot_schrabidium", 1, 256.0F, false),
            // HbmWorldGen: 0-3 veins of size 50 at y 15-29, only inside the -450..-350 square.
            new Ore2Definition("ore_australium", "self", 1, 1, 5.0F, 10.0F, "",
                    "overworld", "minecraft:stone", 0, 3, 50, 15, 29, "hbm:nugget_australium", 1, 2.5F, true),
            // Schist ores: generateOre(..., lithiumSpawn 6, size 6, 30, 10, stone_gneiss).
            new Ore2Definition("ore_gneiss_lithium", "self", 1, 1, 1.5F, 10.0F, "",
                    "overworld", "hbm:stone_gneiss", 6, 6, 6, 30, 39, "hbm:lithium", 1, 10.0F, true),
            // generateOre(..., gassshaleSpawn 5 * 3, size 10, 30, 10, stone_gneiss).
            new Ore2Definition("ore_gneiss_gas", "self", 1, 1, 1.5F, 10.0F, "",
                    "overworld", "hbm:stone_gneiss", 15, 15, 10, 30, 39, "", 0, 0.0F, true),
            // BlockDepthOre: unbreakable, drops the item, DepthDeposit host stone_depth is missing.
            new Ore2Definition("ore_depth_cinnebar", "hbm:cinnebar", 2, 4, -1.0F, 10.0F, "",
                    "", "", 0, 0, 0, 0, 0, "", 0, 0.0F, false),
            new Ore2Definition("ore_depth_borax", "hbm:powder_borax", 1, 1, -1.0F, 10.0F, "",
                    "", "", 0, 0, 0, 0, 0, "", 0, 0.0F, false),
            new Ore2Definition("ore_depth_nether_neodymium", "hbm:fragment_neodymium", 2, 3, -1.0F, 10.0F, "",
                    "", "", 0, 0, 0, 0, 0, "", 0, 0.0F, false),
            // BlockOreBasalt metas, flattened; getDrops uses quantityDropped only, so no fortune.
            new Ore2Definition("ore_basalt_sulfur", "hbm:sulfur", 1, 1, 5.0F, 10.0F, "",
                    "", "", 0, 0, 0, 0, 0, "", 0, 0.0F, false),
            new Ore2Definition("ore_basalt_fluorite", "hbm:fluorite", 1, 1, 5.0F, 10.0F, "",
                    "", "", 0, 0, 0, 0, 0, "", 0, 0.0F, false),
            new Ore2Definition("ore_basalt_asbestos", "hbm:ingot_asbestos", 1, 1, 5.0F, 10.0F, "",
                    "", "", 0, 0, 0, 0, 0, "", 0, 0.0F, false),
            new Ore2Definition("ore_basalt_gem", "hbm:gem_volcanic", 1, 1, 5.0F, 10.0F, "",
                    "", "", 0, 0, 0, 0, 0, "", 0, 0.0F, false),
            new Ore2Definition("ore_basalt_molysite", "hbm:powder_molysite", 1, 1, 5.0F, 10.0F, "",
                    "", "", 0, 0, 0, 0, 0, "", 0, 0.0F, false),
            // BlockMeteorOre metas, flattened; drop themselves, smelt like SmeltingRecipes.
            new Ore2Definition("ore_meteor_iron", "self", 1, 1, 5.0F, 10.0F, "",
                    "", "", 0, 0, 0, 0, 0, "minecraft:iron_ingot", 16, 10.0F, false),
            new Ore2Definition("ore_meteor_copper", "self", 1, 1, 5.0F, 10.0F, "",
                    "", "", 0, 0, 0, 0, 0, "hbm:ingot_copper", 16, 10.0F, false),
            new Ore2Definition("ore_meteor_aluminium", "self", 1, 1, 5.0F, 10.0F, "",
                    "", "", 0, 0, 0, 0, 0, "hbm:chunk_cryolite", 16, 10.0F, false),
            // SmeltingRecipes wants chunk_ore RARE x16, which the port does not have; no recipe is invented.
            new Ore2Definition("ore_meteor_rareearth", "self", 1, 1, 5.0F, 10.0F, "",
                    "", "", 0, 0, 0, 0, 0, "", 0, 0.0F, false),
            new Ore2Definition("ore_meteor_cobalt", "self", 1, 1, 5.0F, 10.0F, "",
                    "", "", 0, 0, 0, 0, 0, "hbm:ingot_cobalt", 4, 10.0F, false));

    /**
     * The original depth deposits, kept as data because their host strata are missing.
     * {@code DepthDeposit.generateCondition*} ran with {@code rand.nextInt(chance) == 0}, a sphere
     * of {@code size} radius, {@code size * fill} ore radius and the filler
     * {@code stone_depth}/{@code stone_depth_nether}; the nether neodymium deposit had a second
     * band at 125 (the original generator skips y > 126).
     */
    public static final List<DepthDepositDef> DEPTH_DEPOSITS = List.of(
            new DepthDepositDef("ore_depth_cinnebar", "overworld", "hbm:stone_depth", 16, 5, 0.8D, 0, 2),
            new DepthDepositDef("ore_depth_borax", "overworld", "hbm:stone_depth", 16, 5, 0.8D, 0, 2),
            new DepthDepositDef("ore_depth_nether_neodymium", "nether", "hbm:stone_depth_nether", 16, 7, 0.6D, 0, 2),
            new DepthDepositDef("ore_depth_nether_neodymium", "nether", "hbm:stone_depth_nether", 16, 7, 0.6D, 125, 127));

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Block>> BLOCK_MAP = new LinkedHashMap<>();
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    /** {@code hbm:within_square}, installed on the first placement modifier registry event. */
    public static PlacementModifierType<WithinSquarePlacement> WITHIN_SQUARE;
    private static boolean registered;

    static {
        for (Ore2Definition ore : ORES) {
            RegistryObject<Block> block = BLOCKS.register(ore.id(), () -> createBlock(ore));
            BLOCK_MAP.put(ore.id(), block);
            ITEM_MAP.put(ore.id(), ITEMS.register(ore.id(), () -> new BlockItem(block.get(), new Item.Properties())));
        }
    }

    private Ores2Registration() { }

    private static Block createBlock(Ore2Definition ore) {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
                .strength(ore.hardness(), ore.resistance()).sound(SoundType.STONE);
        if (ore.unbreakable()) return new Block(properties);
        properties.requiresCorrectToolForDrops();
        if (ore.id().equals("ore_schrabidium")) return new RadioactiveOreBlock(properties, 0.1F);
        if (ore.id().equals("ore_basalt_asbestos")) return new BasaltAsbestosOreBlock(properties);
        return new Block(properties);
    }

    public static Block block(String id) {
        RegistryObject<Block> block = BLOCK_MAP.get(id);
        return block == null ? null : block.get();
    }

    public static Item item(String id) {
        RegistryObject<Item> item = ITEM_MAP.get(id);
        return item == null ? null : item.get();
    }

    /** Every added ore that ships world generation, in manifest order. */
    public static List<Ore2Definition> worldgenOres() {
        List<Ore2Definition> result = new ArrayList<>();
        for (Ore2Definition ore : ORES) {
            if (ore.hasWorldgen()) result.add(ore);
        }
        return result;
    }

    /** Registers the ore blocks, the block items and the placement modifier type. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(Ores2Registration::addCreativeItems);
        modBus.addListener(Ores2Registration::onRegister);
    }

    private static void onRegister(RegisterEvent event) {
        if (WITHIN_SQUARE != null || !event.getRegistryKey().equals(Registries.PLACEMENT_MODIFIER_TYPE)) return;
        WITHIN_SQUARE = () -> WithinSquarePlacement.CODEC;
        event.register(Registries.PLACEMENT_MODIFIER_TYPE, new ResourceLocation(HbmPort.MOD_ID, "within_square"),
                () -> WITHIN_SQUARE);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) ITEM_MAP.values().forEach(event::accept);
    }
}
