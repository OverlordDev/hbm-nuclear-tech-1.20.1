package com.hbm.port.entity.mob;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.mob.botprime.EntityBOTPrimeBase;
import com.hbm.port.entity.mob.botprime.EntityBOTPrimeBody;
import com.hbm.port.entity.mob.botprime.EntityBOTPrimeHead;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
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

/**
 * Registration of the reserved mob batch: the three crabs, the five creeper variants,
 * {@code EntityParasiteMaggot}, {@code EntityRubble}, BOT Prime head and body with the
 * {@code spawn_worm} item, and the phosgene mist the phosgene creeper spawns.
 *
 * <p>Ids, tracking ranges and spawn egg colours are the original ones from
 * {@code EntityMappings}: {@code addMob} entries track 80 blocks at update interval 3 (here
 * 80 / 16 chunks like the glyphid registrations), {@code addEntity} entries for rubble and the
 * worm track 1000 at interval 1. Natural spawns are the three {@code addSpawn} lists (phosgene
 * weight 5, volatile 10, gold 1, group 1-1, all overworld biomes) expressed as biome modifier
 * JSONs plus the per-variant placement rules (phosgene overworld only; volatile and gold at or
 * below Y 40 in the overworld).</p>
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited. This class therefore
 * self-registers from {@code FMLConstructModEvent} and also exposes the required
 * {@link #register(IEventBus)} entry point; the guard makes a second call harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MobRegistration {
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);

    private static final int MOB_TRACKING = 80 / 16;
    private static final int MOB_UPDATE_INTERVAL = 3;
    private static final int LONG_TRACKING = 1_000 / 16;
    private static final int MIST_TRACKING = 250 / 16;

    public static final RegistryObject<EntityType<EntityCyberCrab>> CYBER_CRAB = ENTITY_TYPES.register("entity_cyber_crab",
            () -> EntityType.Builder.of(EntityCyberCrab::new, MobCategory.MONSTER)
                    .sized(0.75F, 0.35F).clientTrackingRange(MOB_TRACKING)
                    .updateInterval(MOB_UPDATE_INTERVAL).build("entity_cyber_crab"));
    public static final RegistryObject<EntityType<EntityTeslaCrab>> TESLA_CRAB = ENTITY_TYPES.register("entity_tesla_crab",
            () -> EntityType.Builder.of(EntityTeslaCrab::new, MobCategory.MONSTER)
                    .sized(0.75F, 1.25F).clientTrackingRange(MOB_TRACKING)
                    .updateInterval(MOB_UPDATE_INTERVAL).build("entity_tesla_crab"));
    public static final RegistryObject<EntityType<EntityTaintCrab>> TAINT_CRAB = ENTITY_TYPES.register("entity_taint_crab",
            () -> EntityType.Builder.of(EntityTaintCrab::new, MobCategory.MONSTER)
                    .sized(1.25F, 1.25F).clientTrackingRange(MOB_TRACKING)
                    .updateInterval(MOB_UPDATE_INTERVAL).build("entity_taint_crab"));

    public static final RegistryObject<EntityType<EntityCreeperNuclear>> NUCLEAR_CREEPER = ENTITY_TYPES.register(
            "entity_mob_nuclear_creeper",
            () -> EntityType.Builder.of(EntityCreeperNuclear::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.7F).clientTrackingRange(MOB_TRACKING)
                    .updateInterval(MOB_UPDATE_INTERVAL).build("entity_mob_nuclear_creeper"));
    public static final RegistryObject<EntityType<EntityCreeperTainted>> TAINTED_CREEPER = ENTITY_TYPES.register(
            "entity_mob_tainted_creeper",
            () -> EntityType.Builder.of(EntityCreeperTainted::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.7F).clientTrackingRange(MOB_TRACKING)
                    .updateInterval(MOB_UPDATE_INTERVAL).build("entity_mob_tainted_creeper"));
    public static final RegistryObject<EntityType<EntityCreeperPhosgene>> PHOSGENE_CREEPER = ENTITY_TYPES.register(
            "entity_mob_phosgene_creeper",
            () -> EntityType.Builder.of(EntityCreeperPhosgene::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.7F).clientTrackingRange(MOB_TRACKING)
                    .updateInterval(MOB_UPDATE_INTERVAL).build("entity_mob_phosgene_creeper"));
    public static final RegistryObject<EntityType<EntityCreeperVolatile>> VOLATILE_CREEPER = ENTITY_TYPES.register(
            "entity_mob_volatile_creeper",
            () -> EntityType.Builder.of(EntityCreeperVolatile::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.7F).clientTrackingRange(MOB_TRACKING)
                    .updateInterval(MOB_UPDATE_INTERVAL).build("entity_mob_volatile_creeper"));
    public static final RegistryObject<EntityType<EntityCreeperGold>> GOLD_CREEPER = ENTITY_TYPES.register(
            "entity_mob_gold_creeper",
            () -> EntityType.Builder.of(EntityCreeperGold::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.7F).clientTrackingRange(MOB_TRACKING)
                    .updateInterval(MOB_UPDATE_INTERVAL).build("entity_mob_gold_creeper"));

    public static final RegistryObject<EntityType<EntityParasiteMaggot>> PARASITE_MAGGOT = ENTITY_TYPES.register(
            "entity_parasite_maggot",
            () -> EntityType.Builder.of(EntityParasiteMaggot::new, MobCategory.MONSTER)
                    .sized(0.3F, 0.7F).clientTrackingRange(MOB_TRACKING)
                    .updateInterval(MOB_UPDATE_INTERVAL).build("entity_parasite_maggot"));

    public static final RegistryObject<EntityType<EntityRubble>> RUBBLE = ENTITY_TYPES.register("entity_rubble",
            () -> EntityType.Builder.<EntityRubble>of(EntityRubble::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(LONG_TRACKING)
                    .updateInterval(1).build("entity_rubble"));

    public static final RegistryObject<EntityType<EntityBOTPrimeHead>> BOT_HEAD = ENTITY_TYPES.register(
            "entity_balls_o_tron",
            () -> EntityType.Builder.of(EntityBOTPrimeHead::new, MobCategory.MONSTER)
                    .sized(3.0F, 3.0F).fireImmune().clientTrackingRange(LONG_TRACKING)
                    .updateInterval(1).build("entity_balls_o_tron"));
    public static final RegistryObject<EntityType<EntityBOTPrimeBody>> BOT_BODY = ENTITY_TYPES.register(
            "entity_balls_o_tron_seg",
            () -> EntityType.Builder.of(EntityBOTPrimeBody::new, MobCategory.MONSTER)
                    .sized(2.0F, 2.0F).fireImmune().clientTrackingRange(LONG_TRACKING)
                    .updateInterval(1).build("entity_balls_o_tron_seg"));

    public static final RegistryObject<EntityType<EntityPhosgeneMist>> PHOSGENE_MIST = ENTITY_TYPES.register(
            "entity_phosgene_mist",
            () -> EntityType.Builder.<EntityPhosgeneMist>of(EntityPhosgeneMist::new, MobCategory.MISC)
                    .sized(10F, 5F).clientTrackingRange(MIST_TRACKING)
                    .updateInterval(3).build("entity_phosgene_mist"));

    private static final List<RegistryObject<Item>> SPAWN_EGGS = new ArrayList<>();

    public static final RegistryObject<Item> CYBER_CRAB_SPAWN_EGG =
            spawnEgg("cyber_crab_spawn_egg", CYBER_CRAB, 0xAAAAAA, 0x444444);
    public static final RegistryObject<Item> TESLA_CRAB_SPAWN_EGG =
            spawnEgg("tesla_crab_spawn_egg", TESLA_CRAB, 0xAAAAAA, 0x440000);
    public static final RegistryObject<Item> TAINT_CRAB_SPAWN_EGG =
            spawnEgg("taint_crab_spawn_egg", TAINT_CRAB, 0xAAAAAA, 0xFF00FF);
    public static final RegistryObject<Item> NUCLEAR_CREEPER_SPAWN_EGG =
            spawnEgg("nuclear_creeper_spawn_egg", NUCLEAR_CREEPER, 0x204131, 0x75CE00);
    public static final RegistryObject<Item> TAINTED_CREEPER_SPAWN_EGG =
            spawnEgg("tainted_creeper_spawn_egg", TAINTED_CREEPER, 0x813b9b, 0xd71fdd);
    public static final RegistryObject<Item> PHOSGENE_CREEPER_SPAWN_EGG =
            spawnEgg("phosgene_creeper_spawn_egg", PHOSGENE_CREEPER, 0xE3D398, 0xB8A06B);
    public static final RegistryObject<Item> VOLATILE_CREEPER_SPAWN_EGG =
            spawnEgg("volatile_creeper_spawn_egg", VOLATILE_CREEPER, 0xC28153, 0x4D382C);
    public static final RegistryObject<Item> GOLD_CREEPER_SPAWN_EGG =
            spawnEgg("gold_creeper_spawn_egg", GOLD_CREEPER, 0xECC136, 0x9E8B3E);
    public static final RegistryObject<Item> PARASITE_MAGGOT_SPAWN_EGG =
            spawnEgg("parasite_maggot_spawn_egg", PARASITE_MAGGOT, 0xd0d0d0, 0x808080);

    /** {@code ModItems.spawn_worm}: the shared {@code ItemChopper} worm branch. */
    public static final RegistryObject<Item> SPAWN_WORM =
            ITEMS.register("spawn_worm", ItemSpawnWorm::new);

    private static boolean registered;

    private MobRegistration() { }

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
        modBus.addListener(MobRegistration::onAttributes);
        modBus.addListener(MobRegistration::addCreativeItems);
        modBus.addListener(MobRegistration::onCommonSetup);
    }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(CYBER_CRAB.get(), EntityCyberCrab.createAttributes().build());
        event.put(TESLA_CRAB.get(), EntityTeslaCrab.createAttributes().build());
        event.put(TAINT_CRAB.get(), EntityTaintCrab.createAttributes().build());
        event.put(NUCLEAR_CREEPER.get(), EntityCreeperNuclear.createAttributes().build());
        event.put(TAINTED_CREEPER.get(), EntityCreeperTainted.createAttributes().build());
        event.put(PHOSGENE_CREEPER.get(), EntityCreeperPhosgene.createAttributes().build());
        event.put(VOLATILE_CREEPER.get(), EntityCreeperVolatile.createAttributes().build());
        event.put(GOLD_CREEPER.get(), EntityCreeperGold.createAttributes().build());
        event.put(PARASITE_MAGGOT.get(), EntityParasiteMaggot.createAttributes().build());
        event.put(BOT_HEAD.get(), EntityBOTPrimeHead.createAttributes().build());
        event.put(BOT_BODY.get(), EntityBOTPrimeBase.createAttributes().build());
    }

    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ground(CYBER_CRAB.get());
            ground(TESLA_CRAB.get());
            ground(TAINT_CRAB.get());
            ground(NUCLEAR_CREEPER.get());
            ground(TAINTED_CREEPER.get());
            ground(PARASITE_MAGGOT.get());
            SpawnPlacements.register(PHOSGENE_CREEPER.get(), SpawnPlacements.Type.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (type, level, spawnType, pos, random) -> level.getDifficulty() != Difficulty.PEACEFUL
                            && level.getLevel().dimension() == Level.OVERWORLD);
            SpawnPlacements.register(VOLATILE_CREEPER.get(), SpawnPlacements.Type.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (type, level, spawnType, pos, random) -> level.getDifficulty() != Difficulty.PEACEFUL
                            && pos.getY() <= 40
                            && level.getLevel().dimension() == Level.OVERWORLD);
            SpawnPlacements.register(GOLD_CREEPER.get(), SpawnPlacements.Type.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (type, level, spawnType, pos, random) -> level.getDifficulty() != Difficulty.PEACEFUL
                            && pos.getY() <= 40
                            && level.getLevel().dimension() == Level.OVERWORLD);
        });
    }

    private static <T extends Mob> void ground(EntityType<T> type) {
        SpawnPlacements.register(type, SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (entityType, level, spawnType, pos, random) -> level.getDifficulty() != Difficulty.PEACEFUL);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            SPAWN_EGGS.forEach(event::accept);
            event.accept(SPAWN_WORM);
        }
    }

    /** Spawn eggs, in the original {@code EntityMappings} order. */
    public static List<RegistryObject<Item>> spawnEggs() {
        return new ArrayList<>(SPAWN_EGGS);
    }
}
