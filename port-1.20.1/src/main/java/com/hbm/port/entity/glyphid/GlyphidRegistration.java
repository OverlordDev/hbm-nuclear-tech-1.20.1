package com.hbm.port.entity.glyphid;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import com.hbm.port.HbmPort;

/**
 * Registration of the glyphid stage: the six mobs of this stage, the hive waypoint carrier, the
 * three acid entities they need, the six spawn eggs and the original {@code egg_glyphid} item.
 *
 * <p>Ids, tracking ranges and update intervals are the original ones from
 * {@code EntityMappings} / {@code ModEntityList.registerEntity}: mobs use an 80 block tracking
 * range with an update interval of 3, the acid bomb and chemical spray 1000 blocks, the waypoint
 * and mist 250 blocks. 1.7.10 tracking ranges are blocks while 1.20.1 counts chunks, so the
 * original block range is divided by 16 here. Spawn egg colours are the {@code addMob} colours of
 * {@code EntityMappings}.</p>
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited. This class therefore
 * self-registers from {@link FMLConstructModEvent} and also exposes the required
 * {@link #register(IEventBus)} entry point; the guard makes a second call harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class GlyphidRegistration {
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);

    private static final int MOB_TRACKING = 80 / 16;
    private static final int MOB_UPDATE_INTERVAL = 3;
    private static final int PROJECTILE_TRACKING = 1_000 / 16;
    private static final int WAYPOINT_TRACKING = 250 / 16;

    public static final RegistryObject<EntityType<EntityGlyphid>> GLYPHID = ENTITY_TYPES.register("entity_glyphid",
            () -> EntityType.Builder.of(EntityGlyphid::new, MobCategory.MONSTER)
                    .sized(1.75F, 1.0F).clientTrackingRange(MOB_TRACKING).updateInterval(MOB_UPDATE_INTERVAL)
                    .build("entity_glyphid"));
    public static final RegistryObject<EntityType<EntityGlyphidScout>> GLYPHID_SCOUT = ENTITY_TYPES.register("entity_glyphid_scout",
            () -> EntityType.Builder.of(EntityGlyphidScout::new, MobCategory.MONSTER)
                    .sized(1.25F, 0.75F).clientTrackingRange(MOB_TRACKING).updateInterval(MOB_UPDATE_INTERVAL)
                    .build("entity_glyphid_scout"));
    public static final RegistryObject<EntityType<EntityGlyphidBrawler>> GLYPHID_BRAWLER = ENTITY_TYPES.register("entity_glyphid_brawler",
            () -> EntityType.Builder.of(EntityGlyphidBrawler::new, MobCategory.MONSTER)
                    .sized(2F, 1.125F).clientTrackingRange(MOB_TRACKING).updateInterval(MOB_UPDATE_INTERVAL)
                    .build("entity_glyphid_brawler"));
    public static final RegistryObject<EntityType<EntityGlyphidBombardier>> GLYPHID_BOMBARDIER = ENTITY_TYPES.register("entity_glyphid_bombardier",
            () -> EntityType.Builder.of(EntityGlyphidBombardier::new, MobCategory.MONSTER)
                    .sized(1.75F, 1.0F).clientTrackingRange(MOB_TRACKING).updateInterval(MOB_UPDATE_INTERVAL)
                    .build("entity_glyphid_bombardier"));
    public static final RegistryObject<EntityType<EntityGlyphidDigger>> GLYPHID_DIGGER = ENTITY_TYPES.register("entity_glyphid_digger",
            () -> EntityType.Builder.of(EntityGlyphidDigger::new, MobCategory.MONSTER)
                    .sized(1.75F, 1.0F).clientTrackingRange(MOB_TRACKING).updateInterval(MOB_UPDATE_INTERVAL)
                    .build("entity_glyphid_digger"));
    public static final RegistryObject<EntityType<EntityGlyphidBehemoth>> GLYPHID_BEHEMOTH = ENTITY_TYPES.register("entity_glyphid_behemoth",
            () -> EntityType.Builder.of(EntityGlyphidBehemoth::new, MobCategory.MONSTER)
                    .sized(2.5F, 1.5F).clientTrackingRange(MOB_TRACKING).updateInterval(MOB_UPDATE_INTERVAL)
                    .build("entity_glyphid_behemoth"));

    public static final RegistryObject<EntityType<GlyphidWaypoint>> WAYPOINT = ENTITY_TYPES.register("entity_waypoint",
            () -> EntityType.Builder.<GlyphidWaypoint>of(GlyphidWaypoint::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F).clientTrackingRange(WAYPOINT_TRACKING).updateInterval(3)
                    .build("entity_waypoint"));
    public static final RegistryObject<EntityType<GlyphidAcidBombEntity>> ACID_BOMB = ENTITY_TYPES.register("entity_acid_bomb",
            () -> EntityType.Builder.<GlyphidAcidBombEntity>of(GlyphidAcidBombEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(PROJECTILE_TRACKING).updateInterval(1)
                    .build("entity_acid_bomb"));
    public static final RegistryObject<EntityType<GlyphidAcidSplashEntity>> ACID_SPLASH = ENTITY_TYPES.register("entity_chemthrower_splash",
            () -> EntityType.Builder.<GlyphidAcidSplashEntity>of(GlyphidAcidSplashEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(PROJECTILE_TRACKING).updateInterval(1)
                    .build("entity_chemthrower_splash"));
    public static final RegistryObject<EntityType<GlyphidAcidMistEntity>> ACID_MIST = ENTITY_TYPES.register("entity_mist",
            () -> EntityType.Builder.<GlyphidAcidMistEntity>of(GlyphidAcidMistEntity::new, MobCategory.MISC)
                    .sized(10F, 4F).clientTrackingRange(WAYPOINT_TRACKING).updateInterval(3)
                    .build("entity_mist"));

    /** {@code ModItems.egg_glyphid}: a plain item, not a spawn egg. */
    public static final RegistryObject<Item> EGG_GLYPHID = ITEMS.register("egg_glyphid",
            () -> new Item(new Item.Properties()));

    private static final List<RegistryObject<Item>> SPAWN_EGGS = new ArrayList<>();

    /** One spawn egg per glyphid; colours are the {@code EntityMappings.addMob} pair. */
    public static final RegistryObject<Item> GLYPHID_SPAWN_EGG = spawnEgg("glyphid_spawn_egg", GLYPHID, 0x724A21, 0xD2BB72);
    public static final RegistryObject<Item> GLYPHID_SCOUT_SPAWN_EGG = spawnEgg("glyphid_scout_spawn_egg", GLYPHID_SCOUT, 0x273038, 0xB9E36B);
    public static final RegistryObject<Item> GLYPHID_BRAWLER_SPAWN_EGG = spawnEgg("glyphid_brawler_spawn_egg", GLYPHID_BRAWLER, 0x273038, 0xD2BB72);
    public static final RegistryObject<Item> GLYPHID_BOMBARDIER_SPAWN_EGG = spawnEgg("glyphid_bombardier_spawn_egg", GLYPHID_BOMBARDIER, 0xDDD919, 0xDBB79D);
    public static final RegistryObject<Item> GLYPHID_DIGGER_SPAWN_EGG = spawnEgg("glyphid_digger_spawn_egg", GLYPHID_DIGGER, 0x273038, 0x724A21);
    public static final RegistryObject<Item> GLYPHID_BEHEMOTH_SPAWN_EGG = spawnEgg("glyphid_behemoth_spawn_egg", GLYPHID_BEHEMOTH, 0x267F00, 0xD2BB72);

    private static boolean registered;

    private GlyphidRegistration() { }

    private static <T extends Mob> RegistryObject<Item> spawnEgg(String id, RegistryObject<EntityType<T>> type,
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
        modBus.addListener(GlyphidRegistration::onAttributes);
        modBus.addListener(GlyphidRegistration::addCreativeItems);
        modBus.addListener(GlyphidRegistration::onCommonSetup);
    }

    /** Self-registration so the stage works although {@code HbmPort} is owned by the merge step. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(GLYPHID.get(), EntityGlyphid.createAttributes().build());
        event.put(GLYPHID_SCOUT.get(), EntityGlyphidScout.createAttributes().build());
        event.put(GLYPHID_BRAWLER.get(), EntityGlyphidBrawler.createAttributes().build());
        event.put(GLYPHID_BOMBARDIER.get(), EntityGlyphidBombardier.createAttributes().build());
        event.put(GLYPHID_DIGGER.get(), EntityGlyphidDigger.createAttributes().build());
        event.put(GLYPHID_BEHEMOTH.get(), EntityGlyphidBehemoth.createAttributes().build());
    }

    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            SpawnPlacements.register(GLYPHID.get(), SpawnPlacements.Type.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EntityGlyphid::checkGlyphidSpawnRules);
            SpawnPlacements.register(GLYPHID_SCOUT.get(), SpawnPlacements.Type.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EntityGlyphidScout::checkScoutSpawnRules);
            SpawnPlacements.register(GLYPHID_BRAWLER.get(), SpawnPlacements.Type.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EntityGlyphid::checkGlyphidSpawnRules);
            SpawnPlacements.register(GLYPHID_BOMBARDIER.get(), SpawnPlacements.Type.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EntityGlyphid::checkGlyphidSpawnRules);
            SpawnPlacements.register(GLYPHID_DIGGER.get(), SpawnPlacements.Type.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EntityGlyphid::checkGlyphidSpawnRules);
            SpawnPlacements.register(GLYPHID_BEHEMOTH.get(), SpawnPlacements.Type.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EntityGlyphid::checkGlyphidSpawnRules);
        });
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) SPAWN_EGGS.forEach(event::accept);
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) event.accept(EGG_GLYPHID);
    }

    /** Spawn eggs, in the original variant order. */
    public static List<RegistryObject<Item>> spawnEggs() {
        return new ArrayList<>(SPAWN_EGGS);
    }
}
