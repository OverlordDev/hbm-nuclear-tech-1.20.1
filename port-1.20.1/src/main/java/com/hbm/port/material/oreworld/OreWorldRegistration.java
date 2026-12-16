package com.hbm.port.material.oreworld;

import com.hbm.port.HbmPort;
import com.hbm.port.block.deco.NoSpawnBlock;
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
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the ten original ore/deposit blocks left out by the earlier ore slices:
 * {@code ore_rare}, {@code ore_gneiss_rare}, {@code ore_nether_coal},
 * {@code ore_nether_smoldering}, {@code ore_nether_fire}, {@code ore_alexandrite},
 * {@code ore_depth_zirconium}, {@code ore_bedrock_oil}, {@code ore_volcano} and
 * {@code ore_tikite}, plus the two worldgen feature types behind the smoldering and bedrock-oil
 * features and the {@code tileentity_fissure} block entity.
 *
 * <p>Properties follow {@code ModBlocks}: Material.rock (stone sound) for every block,
 * hardness/resistance exactly as declared, light level 15 for {@code ore_volcano} and
 * {@code ore_nether_smoldering}, 10 for {@code ore_nether_coal}, 0 elsewhere. Breakable ores
 * keep the original harvest level 0 ({@code requiresCorrectToolForDrops} plus the local
 * {@code hbm:oreworld_pickaxe} tag); the depth ores, {@code ore_bedrock_oil} and
 * {@code ore_volcano} are unbreakable and carry no pickaxe entry, matching the earlier depth
 * and bedrock ore conventions. {@code ore_bedrock_oil} keeps {@code noMobSpawn}. Original
 * creative tab {@code MainRegistry.blockTab} maps to {@code CreativeModeTabs.NATURAL_BLOCKS}.</p>
 *
 * <p>{@code HbmPort} is merge-owned and not edited: {@link #onConstruct(FMLConstructModEvent)}
 * self-registers this slice through {@code @Mod.EventBusSubscriber}; the {@code registered}
 * guard makes an explicit merge-time {@code OreWorldRegistration.register(modBus)} call
 * harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class OreWorldRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<LootItemFunctionType> LOOT_FUNCTIONS =
            DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE, HbmPort.MOD_ID);
    /** Fortune cap helper for the alexandrite loot table; see {@link OreCapCountFunction}. */
    public static final RegistryObject<LootItemFunctionType> LOOT_CAP_COUNT = LOOT_FUNCTIONS.register(
            "oreworld_cap_count", () -> new LootItemFunctionType(new OreCapCountFunction.FunctionSerializer()));
    private static final Map<String, RegistryObject<Block>> BLOCK_MAP = new LinkedHashMap<>();
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();

    /** {@code ModBlocks.ore_rare}: BlockOre, 5 / 10, stone sound. */
    public static final RegistryObject<Block> ORE_RARE = ore("ore_rare", 5.0F, 10.0F, true, false);
    /** {@code ModBlocks.ore_gneiss_rare}: BlockOre, 1.5 / 10, stone sound. */
    public static final RegistryObject<Block> ORE_GNEISS_RARE = ore("ore_gneiss_rare", 1.5F, 10.0F, true, false);
    /** {@code ModBlocks.ore_nether_coal}: BlockNetherCoal, 0.4 / 10, light 10. */
    public static final RegistryObject<Block> ORE_NETHER_COAL = reg("ore_nether_coal",
            () -> new NetherCoalBlock(BlockBehaviour.Properties.of().strength(0.4F, 10.0F)
                    .sound(SoundType.STONE).lightLevel(state -> 10).requiresCorrectToolForDrops()));
    /** {@code ModBlocks.ore_nether_smoldering}: BlockSmolder, 0.4 / 10, light 15. */
    public static final RegistryObject<Block> ORE_NETHER_SMOLDERING = reg("ore_nether_smoldering",
            () -> new SmolderingBlock(BlockBehaviour.Properties.of().strength(0.4F, 10.0F)
                    .sound(SoundType.STONE).lightLevel(state -> 15).requiresCorrectToolForDrops()));
    /** {@code ModBlocks.ore_nether_fire}: BlockOre, 0.4 / 10. */
    public static final RegistryObject<Block> ORE_NETHER_FIRE = ore("ore_nether_fire", 0.4F, 10.0F, true, false);
    /** {@code ModBlocks.ore_alexandrite}: BlockDepthOre, unbreakable / 10. */
    public static final RegistryObject<Block> ORE_ALEXANDRITE = depthOre("ore_alexandrite");
    /** {@code ModBlocks.ore_depth_zirconium}: BlockDepthOre, unbreakable / 10. */
    public static final RegistryObject<Block> ORE_DEPTH_ZIRCONIUM = depthOre("ore_depth_zirconium");
    /** {@code ModBlocks.ore_bedrock_oil}: BlockGeneric noMobSpawn, unbreakable / 1,000,000. */
    public static final RegistryObject<Block> ORE_BEDROCK_OIL = reg("ore_bedrock_oil",
            () -> new NoSpawnBlock(BlockBehaviour.Properties.of().strength(-1.0F, 1_000_000.0F)
                    .sound(SoundType.STONE)));
    /** {@code ModBlocks.ore_volcano}: BlockFissure, unbreakable / 1,000,000, light 15. */
    public static final RegistryObject<Block> ORE_VOLCANO = reg("ore_volcano",
            () -> new FissureBlock(BlockBehaviour.Properties.of().strength(-1.0F, 1_000_000.0F)
                    .sound(SoundType.STONE).lightLevel(state -> 15).randomTicks()));
    /** {@code ModBlocks.ore_tikite}: BlockDragonProof, 5 / 10, stone sound. */
    public static final RegistryObject<Block> ORE_TIKITE = reg("ore_tikite",
            () -> new Block(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.STONE).requiresCorrectToolForDrops()));

    /** {@code TileEntityFissure} ({@code tileentity_fissure} in the original mappings). */
    public static final RegistryObject<BlockEntityType<FissureEntity>> FISSURE_ENTITY =
            BLOCK_ENTITIES.register("tileentity_fissure",
                    () -> BlockEntityType.Builder.of(FissureEntity::new, ORE_VOLCANO.get()).build(null));

    public static final ResourceLocation SMOLDERING_FEATURE_ID =
            new ResourceLocation(HbmPort.MOD_ID, "smoldering_feature");
    public static final SmolderingFeature SMOLDERING_FEATURE =
            new SmolderingFeature(NoneFeatureConfiguration.CODEC);
    public static final ResourceLocation BEDROCK_OIL_FEATURE_ID =
            new ResourceLocation(HbmPort.MOD_ID, "bedrock_oil_feature");
    public static final BedrockOilFeature BEDROCK_OIL_FEATURE =
            new BedrockOilFeature(NoneFeatureConfiguration.CODEC);
    /** All ten blocks in registration order. */
    public static final List<RegistryObject<Block>> ALL = List.of(ORE_RARE, ORE_GNEISS_RARE, ORE_NETHER_COAL,
            ORE_NETHER_SMOLDERING, ORE_NETHER_FIRE, ORE_ALEXANDRITE, ORE_DEPTH_ZIRCONIUM, ORE_BEDROCK_OIL,
            ORE_VOLCANO, ORE_TIKITE);
    /** Breakable ores carrying the local pickaxe tag (depth ores and unbreakable blocks are not). */
    public static final List<String> PICKAXE_ORES = List.of("ore_rare", "ore_gneiss_rare", "ore_nether_coal",
            "ore_nether_smoldering", "ore_nether_fire", "ore_tikite");

    private static boolean registered;
    private static boolean featureRegistered;

    private OreWorldRegistration() { }

    private static RegistryObject<Block> ore(String id, float hardness, float resistance, boolean requiresTool,
            boolean light) {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().strength(hardness, resistance)
                .sound(SoundType.STONE);
        if (requiresTool) properties.requiresCorrectToolForDrops();
        if (light) properties.lightLevel(state -> 15);
        return reg(id, () -> new OreWorldBlock(properties));
    }

    private static RegistryObject<Block> depthOre(String id) {
        return reg(id, () -> new DepthOreBlock(BlockBehaviour.Properties.of()
                .strength(-1.0F, 10.0F).sound(SoundType.STONE)));
    }

    private static RegistryObject<Block> reg(String id, java.util.function.Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(id, factory);
        BLOCK_MAP.put(id, block);
        ITEM_MAP.put(id, ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties())));
        return block;
    }

    public static Block block(String id) {
        RegistryObject<Block> block = BLOCK_MAP.get(id);
        return block == null ? null : block.get();
    }

    public static Item item(String id) {
        RegistryObject<Item> item = ITEM_MAP.get(id);
        return item == null ? null : item.get();
    }

    public static List<String> ids() {
        return List.copyOf(BLOCK_MAP.keySet());
    }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    /** Registers the blocks, items, fissure block entity and feature types; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        LOOT_FUNCTIONS.register(modBus);
        modBus.addListener(OreWorldRegistration::addCreativeItems);
        modBus.addListener(OreWorldRegistration::onRegister);
    }

    private static void onRegister(RegisterEvent event) {
        if (featureRegistered || !event.getRegistryKey().equals(Registries.FEATURE)) return;
        featureRegistered = true;
        event.register(Registries.FEATURE, SMOLDERING_FEATURE_ID, () -> SMOLDERING_FEATURE);
        event.register(Registries.FEATURE, BEDROCK_OIL_FEATURE_ID, () -> BEDROCK_OIL_FEATURE);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            ITEM_MAP.values().forEach(event::accept);
        }
    }
}
