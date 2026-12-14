package com.hbm.port.entity.glyphid;

import com.hbm.port.HbmPort;
import com.hbm.port.block.glyphid.GlyphidBaseBlock;
import com.hbm.port.block.glyphid.GlyphidSpawnerBlock;
import com.hbm.port.block.glyphid.GlyphidSpawnerBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of glyphid stage 2: Big Man Johnson, the blaster, Brenda, their spawn eggs, the
 * hive wall and the egg spawner with its block entity.
 *
 * <p>Ids, tracking ranges and update intervals are the original ones from
 * {@code EntityMappings.addMob} / {@code ModEntityList}: 80 blocks of tracking and update interval
 * 3, divided by 16 for the 1.20.1 chunk-based tracking range. Spawn egg colours are the original
 * {@code addMob} pairs: nuclear {@code 0x267F00 / 0xA0A0A0}, blaster
 * {@code 0xD83737 / 0xDBB79D}, brenda {@code 0x4FC0C0 / 0xA0A0A0}.</p>
 *
 * <p>The original blocks carried their three subtypes as metadata; 1.20.1 has no metadata, so
 * each becomes its own block id ({@code glyphid_base}, {@code glyphid_base_infested},
 * {@code glyphid_base_rad} and the three spawners), the same treatment
 * {@code ColoredConcreteRegistration} uses for the 16 concrete colours. Hardness 0.5 and blast
 * resistance 0 are the original {@code setHardness(0.5F)} values; the original
 * {@code ModSoundTypes.flesh} step sound is not in the port's sound set and is replaced by wart
 * block. The spawner block entity is one type shared by all three variants, with the variant read
 * from the block.</p>
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited; {@link GlyphidRegistration}
 * calls {@link #register(IEventBus)} before registering its own content. The guard keeps a second
 * call harmless.</p>
 */
public final class Glyphid2Registration {
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);

    private static final int MOB_TRACKING = 80 / 16;
    private static final int MOB_UPDATE_INTERVAL = 3;

    public static final RegistryObject<EntityType<EntityGlyphidNuclear>> GLYPHID_NUCLEAR =
            ENTITY_TYPES.register("entity_glyphid_nuclear",
                    () -> EntityType.Builder.of(EntityGlyphidNuclear::new, MobCategory.MONSTER)
                            .sized(2.5F, 1.75F).fireImmune().clientTrackingRange(MOB_TRACKING)
                            .updateInterval(MOB_UPDATE_INTERVAL).build("entity_glyphid_nuclear"));
    public static final RegistryObject<EntityType<EntityGlyphidBlaster>> GLYPHID_BLASTER =
            ENTITY_TYPES.register("entity_glyphid_blaster",
                    () -> EntityType.Builder.of(EntityGlyphidBlaster::new, MobCategory.MONSTER)
                            .sized(2F, 1.125F).clientTrackingRange(MOB_TRACKING)
                            .updateInterval(MOB_UPDATE_INTERVAL).build("entity_glyphid_blaster"));
    public static final RegistryObject<EntityType<EntityGlyphidBrenda>> GLYPHID_BRENDA =
            ENTITY_TYPES.register("entity_glyphid_brenda",
                    () -> EntityType.Builder.of(EntityGlyphidBrenda::new, MobCategory.MONSTER)
                            .sized(2.5F, 1.75F).fireImmune().clientTrackingRange(MOB_TRACKING)
                            .updateInterval(MOB_UPDATE_INTERVAL).build("entity_glyphid_brenda"));

    public static final RegistryObject<Block> GLYPHID_BASE = registerBlock("glyphid_base",
            () -> new GlyphidBaseBlock(hiveProperties()));
    public static final RegistryObject<Block> GLYPHID_BASE_INFESTED = registerBlock("glyphid_base_infested",
            () -> new GlyphidBaseBlock(hiveProperties()));
    public static final RegistryObject<Block> GLYPHID_BASE_RAD = registerBlock("glyphid_base_rad",
            () -> new GlyphidBaseBlock(hiveProperties()));
    public static final RegistryObject<Block> GLYPHID_SPAWNER = registerBlock("glyphid_spawner",
            () -> new GlyphidSpawnerBlock(hiveProperties(), 0));
    public static final RegistryObject<Block> GLYPHID_SPAWNER_INFESTED = registerBlock("glyphid_spawner_infested",
            () -> new GlyphidSpawnerBlock(hiveProperties(), 1));
    public static final RegistryObject<Block> GLYPHID_SPAWNER_RAD = registerBlock("glyphid_spawner_rad",
            () -> new GlyphidSpawnerBlock(hiveProperties(), 2));

    public static final RegistryObject<BlockEntityType<GlyphidSpawnerBlockEntity>> GLYPHID_SPAWNER_ENTITY =
            BLOCK_ENTITIES.register("glyphid_spawner",
                    () -> BlockEntityType.Builder.of(GlyphidSpawnerBlockEntity::new,
                            GLYPHID_SPAWNER.get(), GLYPHID_SPAWNER_INFESTED.get(),
                            GLYPHID_SPAWNER_RAD.get()).build(null));

    private static final List<RegistryObject<Item>> SPAWN_EGGS = new ArrayList<>();

    public static final RegistryObject<Item> GLYPHID_NUCLEAR_SPAWN_EGG =
            spawnEgg("glyphid_nuclear_spawn_egg", GLYPHID_NUCLEAR, 0x267F00, 0xA0A0A0);
    public static final RegistryObject<Item> GLYPHID_BLASTER_SPAWN_EGG =
            spawnEgg("glyphid_blaster_spawn_egg", GLYPHID_BLASTER, 0xD83737, 0xDBB79D);
    public static final RegistryObject<Item> GLYPHID_BRENDA_SPAWN_EGG =
            spawnEgg("glyphid_brenda_spawn_egg", GLYPHID_BRENDA, 0x4FC0C0, 0xA0A0A0);

    private static boolean registered;

    private Glyphid2Registration() { }

    private static BlockBehaviour.Properties hiveProperties() {
        return BlockBehaviour.Properties.of().strength(0.5F, 0.0F).sound(SoundType.WART_BLOCK);
    }

    private static RegistryObject<Block> registerBlock(String name, Supplier<Block> block) {
        RegistryObject<Block> result = BLOCKS.register(name, block);
        ITEMS.register(name, () -> new BlockItem(result.get(), new Item.Properties()));
        return result;
    }

    private static <T extends Mob> RegistryObject<Item> spawnEgg(String id,
                                                                 RegistryObject<EntityType<T>> type,
                                                                 int primaryColor, int secondaryColor) {
        RegistryObject<Item> egg = ITEMS.register(id,
                () -> new ForgeSpawnEggItem(type, primaryColor, secondaryColor, new Item.Properties()));
        SPAWN_EGGS.add(egg);
        return egg;
    }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ENTITY_TYPES.register(modBus);
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(Glyphid2Registration::onAttributes);
        modBus.addListener(Glyphid2Registration::addCreativeItems);
        modBus.addListener(Glyphid2Registration::onCommonSetup);
    }

    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(GLYPHID_NUCLEAR.get(), EntityGlyphidNuclear.createAttributes().build());
        event.put(GLYPHID_BLASTER.get(), EntityGlyphidBlaster.createAttributes().build());
        event.put(GLYPHID_BRENDA.get(), EntityGlyphidBrenda.createAttributes().build());
    }

    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            SpawnPlacements.register(GLYPHID_NUCLEAR.get(), SpawnPlacements.Type.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EntityGlyphid::checkGlyphidSpawnRules);
            SpawnPlacements.register(GLYPHID_BLASTER.get(), SpawnPlacements.Type.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EntityGlyphid::checkGlyphidSpawnRules);
            SpawnPlacements.register(GLYPHID_BRENDA.get(), SpawnPlacements.Type.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EntityGlyphid::checkGlyphidSpawnRules);
        });
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) SPAWN_EGGS.forEach(event::accept);
        if (event.getTabKey() != CreativeModeTabs.BUILDING_BLOCKS) return;
        event.accept(GLYPHID_BASE);
        event.accept(GLYPHID_BASE_INFESTED);
        event.accept(GLYPHID_BASE_RAD);
        event.accept(GLYPHID_SPAWNER);
        event.accept(GLYPHID_SPAWNER_INFESTED);
        event.accept(GLYPHID_SPAWNER_RAD);
    }
}
