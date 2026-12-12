package com.hbm.port.block.deco;

import com.hbm.port.HbmPort;
import com.hbm.port.radiation.RadiationRegistration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the basalt, concrete, dense stone, gneiss, meteor, jungle brick, deco metal and
 * waste ground blocks, called from {@code HbmPort}. Hardness, blast resistance, light level and
 * step sound are copied from the original ModBlocks entries. Basalt and the two static pillars keep
 * the original BlockPillar behaviour (static top/side textures, no axis); concrete pillar and
 * meteor pillar keep the original BlockRotatablePillar behaviour.
 *
 * <p>The waste ground block classes only carry the original contact effects that do not need a
 * TileEntity: glowing mycelium applies the 30 second radiation effect at amplifier 3, burning
 * grass ignites the walker for 5 seconds and frozen dirt applies slowness II for two minutes.
 * Their original random-tick spreading and light-based cleanup depend on the unported TOM save
 * data and radiation cleanup config, so they are deliberately absent. None of these blocks had a
 * chunk radiation value in the original HazardRegistry.</p>
 */
public final class DecoRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final List<RegistryObject<Block>> CREATIVE = new ArrayList<>();

    public static final RegistryObject<Block> BASALT = register("basalt", () -> new Block(stone(5.0F, 10.0F)));
    public static final RegistryObject<Block> BASALT_SMOOTH = register("basalt_smooth", () -> new Block(stone(5.0F, 10.0F)));
    public static final RegistryObject<Block> BASALT_BRICK = register("basalt_brick", () -> new Block(stone(5.0F, 10.0F)));
    public static final RegistryObject<Block> BASALT_POLISHED = register("basalt_polished", () -> new Block(stone(5.0F, 10.0F)));
    public static final RegistryObject<Block> BASALT_TILES = register("basalt_tiles", () -> new Block(stone(5.0F, 10.0F)));

    public static final RegistryObject<Block> CONCRETE_SMOOTH = register("concrete_smooth", () -> new NoSpawnBlock(stone(15.0F, 140.0F)));
    public static final RegistryObject<Block> CONCRETE = register("concrete", () -> new NoSpawnBlock(stone(15.0F, 140.0F)));
    public static final RegistryObject<Block> CONCRETE_PILLAR = register("concrete_pillar", () -> new RotatedPillarBlock(stone(15.0F, 180.0F)));

    public static final RegistryObject<Block> BRICK_CONCRETE = register("brick_concrete", () -> new NoSpawnBlock(stone(15.0F, 160.0F)));
    public static final RegistryObject<Block> BRICK_CONCRETE_MOSSY = register("brick_concrete_mossy", () -> new Block(stone(15.0F, 160.0F)));
    public static final RegistryObject<Block> BRICK_CONCRETE_CRACKED = register("brick_concrete_cracked", () -> new Block(stone(15.0F, 60.0F)));
    public static final RegistryObject<Block> BRICK_CONCRETE_BROKEN = register("brick_concrete_broken", () -> new Block(stone(15.0F, 45.0F)));

    public static final RegistryObject<Block> REINFORCED_STONE = register("reinforced_stone", () -> new Block(stone(15.0F, 100.0F)));

    // Gneiss and chiseled schist.
    public static final RegistryObject<Block> STONE_GNEISS = register("stone_gneiss", () -> new Block(stone(1.5F, 10.0F)));
    public static final RegistryObject<Block> GNEISS_BRICK = register("gneiss_brick", () -> new Block(stone(1.5F, 10.0F)));
    public static final RegistryObject<Block> GNEISS_TILE = register("gneiss_tile", () -> new Block(stone(1.5F, 10.0F)));
    public static final RegistryObject<Block> GNEISS_CHISELED = register("gneiss_chiseled", () -> new Block(stone(1.5F, 10.0F)));

    // CMB and meteorite construction blocks.
    public static final RegistryObject<Block> CMB_BRICK = register("cmb_brick", () -> new Block(stone(25.0F, 5000.0F)));
    public static final RegistryObject<Block> CMB_BRICK_REINFORCED = register("cmb_brick_reinforced",
            () -> new Block(stone(25.0F, 50000.0F)));
    public static final RegistryObject<Block> BLOCK_METEOR = register("block_meteor", () -> new Block(stone(15.0F, 360.0F)));
    public static final RegistryObject<Block> BLOCK_METEOR_COBBLE = register("block_meteor_cobble",
            () -> new Block(stone(15.0F, 360.0F)));
    public static final RegistryObject<Block> BLOCK_METEOR_BROKEN = register("block_meteor_broken",
            () -> new Block(stone(15.0F, 360.0F)));
    public static final RegistryObject<Block> METEOR_POLISHED = register("meteor_polished", () -> new Block(stone(15.0F, 360.0F)));
    public static final RegistryObject<Block> METEOR_BRICK = register("meteor_brick", () -> new Block(stone(15.0F, 360.0F)));
    public static final RegistryObject<Block> METEOR_BRICK_MOSSY = register("meteor_brick_mossy",
            () -> new Block(stone(15.0F, 360.0F)));
    public static final RegistryObject<Block> METEOR_BRICK_CRACKED = register("meteor_brick_cracked",
            () -> new Block(stone(15.0F, 360.0F)));
    public static final RegistryObject<Block> METEOR_BRICK_CHISELED = register("meteor_brick_chiseled",
            () -> new Block(stone(15.0F, 360.0F)));
    public static final RegistryObject<Block> METEOR_PILLAR = register("meteor_pillar",
            () -> new RotatedPillarBlock(stone(15.0F, 360.0F)));

    // Enargite bricks from the jungle temple.
    public static final RegistryObject<Block> BRICK_JUNGLE = register("brick_jungle", () -> new Block(stone(15.0F, 360.0F)));
    public static final RegistryObject<Block> BRICK_JUNGLE_CRACKED = register("brick_jungle_cracked",
            () -> new Block(stone(15.0F, 360.0F)));
    public static final RegistryObject<Block> BRICK_JUNGLE_LAVA = register("brick_jungle_lava",
            () -> new Block(stone(15.0F, 360.0F).lightLevel(state -> 5)));

    // Moon, tektite and gravel ground.
    public static final RegistryObject<Block> MOON_TURF = register("moon_turf",
            () -> new FallingBlock(falling(0.5F, 0.0F, SoundType.SAND)));
    public static final RegistryObject<Block> TEKTITE = register("tektite", () -> new Block(soil(0.5F, SoundType.SAND)));
    public static final RegistryObject<Block> ORE_TEKTITE_OSMIRIDIUM = register("ore_tektite_osmiridium",
            () -> new Block(soil(0.5F, SoundType.SAND)));
    public static final RegistryObject<Block> GRAVEL_OBSIDIAN = register("gravel_obsidian",
            () -> new FallingBlock(falling(5.0F, 20.0F, SoundType.GRAVEL).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> GRAVEL_DIAMOND = register("gravel_diamond",
            () -> new FallingBlock(falling(0.6F, 0.0F, SoundType.GRAVEL)));
    public static final RegistryObject<Block> STONE_CRACKED = register("stone_cracked",
            () -> new FallingBlock(falling(5.0F, 0.0F, SoundType.STONE).requiresCorrectToolForDrops()));

    // Metal deco blocks.
    public static final RegistryObject<Block> DECO_TITANIUM = register("deco_titanium", () -> new Block(stone(5.0F, 10.0F)));
    public static final RegistryObject<Block> DECO_RED_COPPER = register("deco_red_copper", () -> new Block(stone(5.0F, 10.0F)));
    public static final RegistryObject<Block> DECO_TUNGSTEN = register("deco_tungsten", () -> new Block(stone(5.0F, 10.0F)));
    public static final RegistryObject<Block> DECO_ALUMINIUM = register("deco_aluminium", () -> new Block(stone(5.0F, 10.0F)));
    public static final RegistryObject<Block> DECO_STEEL = register("deco_steel", () -> new Block(stone(5.0F, 10.0F)));
    public static final RegistryObject<Block> DECO_RUSTY_STEEL = register("deco_rusty_steel",
            () -> new Block(stone(5.0F, 10.0F)));
    public static final RegistryObject<Block> DECO_LEAD = register("deco_lead", () -> new Block(stone(5.0F, 10.0F)));
    public static final RegistryObject<Block> DECO_BERYLLIUM = register("deco_beryllium", () -> new Block(stone(5.0F, 10.0F)));
    public static final RegistryObject<Block> DECO_RBMK = register("deco_rbmk", () -> new Block(stone(5.0F, 100.0F)));
    public static final RegistryObject<Block> DECO_RBMK_SMOOTH = register("deco_rbmk_smooth",
            () -> new Block(stone(5.0F, 100.0F)));

    // Waste and irradiated ground.
    public static final RegistryObject<Block> WASTE_EARTH = register("waste_earth",
            () -> new WasteEarthBlock(soil(0.6F, SoundType.GRASS), false, false));
    public static final RegistryObject<Block> WASTE_MYCELIUM = register("waste_mycelium",
            () -> new WasteEarthBlock(soil(0.6F, SoundType.GRASS).lightLevel(state -> 15), true, false));
    public static final RegistryObject<Block> BURNING_EARTH = register("burning_earth",
            () -> new WasteEarthBlock(soil(0.6F, SoundType.GRASS), false, true));
    public static final RegistryObject<Block> IMPACT_DIRT = register("impact_dirt", () -> new Block(soil(0.5F, SoundType.GRAVEL)));
    public static final RegistryObject<Block> DIRT_DEAD = register("dirt_dead",
            () -> new FallingBlock(falling(0.5F, 0.0F, SoundType.GRAVEL)));
    public static final RegistryObject<Block> DIRT_OILY = register("dirt_oily",
            () -> new FallingBlock(falling(0.5F, 0.0F, SoundType.GRAVEL)));
    public static final RegistryObject<Block> SAND_DIRTY = register("sand_dirty",
            () -> new FallingBlock(falling(0.5F, 0.0F, SoundType.SAND)));
    public static final RegistryObject<Block> SAND_DIRTY_RED = register("sand_dirty_red",
            () -> new FallingBlock(falling(0.5F, 0.0F, SoundType.SAND)));
    public static final RegistryObject<Block> FROZEN_DIRT = register("frozen_dirt",
            () -> new FrozenDirtBlock(BlockBehaviour.Properties.of().strength(0.5F, 2.5F).sound(SoundType.GLASS)));
    public static final RegistryObject<Block> FROZEN_PLANKS = register("frozen_planks",
            () -> new Block(BlockBehaviour.Properties.of().strength(0.5F, 2.5F).sound(SoundType.GLASS)));
    public static final RegistryObject<Block> WASTE_PLANKS = register("waste_planks",
            () -> new Block(BlockBehaviour.Properties.of().strength(0.5F, 2.5F).sound(SoundType.WOOD)));
    public static final RegistryObject<Block> DIRT = register("dirt", () -> new Block(soil(5.0F, SoundType.GRAVEL)));
    public static final RegistryObject<Block> FROZEN_GRASS = register("frozen_grass",
            () -> new FrozenDirtBlock(BlockBehaviour.Properties.of().strength(0.5F, 2.5F).sound(SoundType.GLASS)));
    public static final RegistryObject<Block> FROZEN_LOG = register("frozen_log",
            () -> new Block(BlockBehaviour.Properties.of().strength(0.5F, 2.5F).sound(SoundType.GLASS)));
    public static final RegistryObject<Block> WASTE_LOG = register("waste_log",
            () -> new Block(BlockBehaviour.Properties.of().strength(5.0F, 2.5F).sound(SoundType.WOOD)));
    public static final RegistryObject<Block> SELLAFIELD_BEDROCK = register("sellafield_bedrock",
            () -> new NoSpawnBlock(BlockBehaviour.Properties.of().strength(-1.0F, 6_000_000.0F).sound(SoundType.STONE)));
    public static final RegistryObject<Block> ASH_DIGAMMA = register("ash_digamma",
            () -> new FallingBlock(falling(0.5F, 150.0F, SoundType.SAND)));

    // The pillar-shaped Block of S'more.
    public static final RegistryObject<Block> BLOCK_SMORE = register("block_smore", () -> new Block(stone(15.0F, 600.0F)));

    private static boolean registered;

    private DecoRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(DecoRegistration::addCreativeItems);
    }

    private static RegistryObject<Block> register(String name, Supplier<Block> block) {
        RegistryObject<Block> result = BLOCKS.register(name, block);
        ITEMS.register(name, () -> new BlockItem(result.get(), new Item.Properties()));
        CREATIVE.add(result);
        return result;
    }

    private static BlockBehaviour.Properties stone(float hardness, float resistance) {
        return BlockBehaviour.Properties.of().strength(hardness, resistance).sound(SoundType.STONE)
                .requiresCorrectToolForDrops();
    }

    /** Ground materials did not require a tool in 1.7.10, so no correct-tool flag is set. */
    private static BlockBehaviour.Properties soil(float hardness, SoundType sound) {
        return BlockBehaviour.Properties.of().strength(hardness, 0.0F).sound(sound);
    }

    private static BlockBehaviour.Properties falling(float hardness, float resistance, SoundType sound) {
        return BlockBehaviour.Properties.of().strength(hardness, resistance).sound(sound);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.BUILDING_BLOCKS) return;
        for (RegistryObject<Block> block : CREATIVE) event.accept(block);
    }

    /** Glowing mycelium and burning grass, ported from {@code WasteEarth#onEntityWalking}. */
    private static final class WasteEarthBlock extends Block {
        private final boolean fungal;
        private final boolean burning;

        private WasteEarthBlock(Properties properties, boolean fungal, boolean burning) {
            super(properties);
            this.fungal = fungal;
            this.burning = burning;
        }

        @Override
        public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            if (level.isClientSide || !(entity instanceof LivingEntity living)) return;
            if (fungal) {
                living.addEffect(new MobEffectInstance(RadiationRegistration.RADIATION_EFFECT.get(), 30 * 20, 3));
            }
            if (burning) living.setSecondsOnFire(5);
        }
    }

    /** Frozen dirt, ported from {@code WasteEarth#onEntityWalking} (slowness II for two minutes). */
    private static final class FrozenDirtBlock extends Block {
        private FrozenDirtBlock(Properties properties) {
            super(properties);
        }

        @Override
        public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            if (level.isClientSide || !(entity instanceof LivingEntity living)) return;
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 2 * 60 * 20, 2));
        }
    }
}
