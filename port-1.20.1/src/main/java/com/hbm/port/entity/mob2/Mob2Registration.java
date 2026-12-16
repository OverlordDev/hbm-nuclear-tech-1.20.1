package com.hbm.port.entity.mob2;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
 * Registration of the mobs2 slice: the remaining original {@code EntityMappings} mobs, the two
 * vehicles that are self-contained, the siege laser, the chopper mine, the Hunter Chopper and UFO
 * with their {@code ItemChopper} spawn items, and the {@code spawn_duck} item.
 *
 * <p>Ids, categories, sizes, fire immunity, tracking ranges (the {@code addMob} entries track 80
 * blocks at interval 3; the {@code addEntity} entries 1000 blocks at interval 1), spill colours and
 * attribute values are the original ones. {@code EntitySiegeCraft}, {@code EntitySiegeTunneler},
 * {@code EntityMeteor}, {@code EntityBomber} and {@code EntityC130} are intentionally absent; see
 * {@code merge/mobs2/NOTES.md} for the exact reasons.</p>
 *
 * <p>{@code HbmPort} is not edited: this class self-registers from {@link FMLConstructModEvent} and
 * also exposes the guarded {@link #register(IEventBus)} entry point for the merge step.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Mob2Registration {
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);

    private static final int MOB_TRACKING = 80 / 16;
    private static final int MOB_UPDATE = 3;
    private static final int LONG_TRACKING = 1_000 / 16;

    public static final RegistryObject<EntityType<EntityMaskMan>> MASK_MAN = ENTITY_TYPES.register(
            "entity_mob_mask_man", () -> EntityType.Builder.of(EntityMaskMan::new, MobCategory.MONSTER)
                    .sized(2.0F, 5.0F).fireImmune().clientTrackingRange(MOB_TRACKING)
                    .updateInterval(MOB_UPDATE).build("entity_mob_mask_man"));
    public static final RegistryObject<EntityType<EntityDuck>> DUCK = ENTITY_TYPES.register(
            "entity_fucc_a_ducc", () -> EntityType.Builder.of(EntityDuck::new, MobCategory.CREATURE)
                    .sized(0.4F, 0.7F).clientTrackingRange(MOB_TRACKING)
                    .updateInterval(MOB_UPDATE).build("entity_fucc_a_ducc"));
    public static final RegistryObject<EntityType<EntityQuackos>> QUACKOS = ENTITY_TYPES.register(
            "entity_elder_one", () -> EntityType.Builder.of(EntityQuackos::new, MobCategory.CREATURE)
                    .sized(7.5F, 17.5F).clientTrackingRange(MOB_TRACKING)
                    .updateInterval(MOB_UPDATE).build("entity_elder_one"));
    public static final RegistryObject<EntityType<EntityPigeon>> PIGEON = ENTITY_TYPES.register(
            "entity_pigeon", () -> EntityType.Builder.of(EntityPigeon::new, MobCategory.CREATURE)
                    .sized(0.5F, 1.0F).clientTrackingRange(MOB_TRACKING)
                    .updateInterval(MOB_UPDATE).build("entity_pigeon"));
    public static final RegistryObject<EntityType<EntityFBI>> FBI = ENTITY_TYPES.register(
            "entity_ntm_fbi", () -> EntityType.Builder.of(EntityFBI::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.8F).fireImmune().clientTrackingRange(MOB_TRACKING)
                    .updateInterval(MOB_UPDATE).build("entity_ntm_fbi"));
    public static final RegistryObject<EntityType<EntityFBIDrone>> FBI_DRONE = ENTITY_TYPES.register(
            "entity_ntm_fbi_drone", () -> EntityType.Builder.of(EntityFBIDrone::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.8F).clientTrackingRange(MOB_TRACKING)
                    .updateInterval(MOB_UPDATE).build("entity_ntm_fbi_drone"));
    public static final RegistryObject<EntityType<EntityRADBeast>> RAD_BEAST = ENTITY_TYPES.register(
            "entity_ntm_radiation_blaze", () -> EntityType.Builder.of(EntityRADBeast::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.8F).fireImmune().clientTrackingRange(MOB_TRACKING)
                    .updateInterval(MOB_UPDATE).build("entity_ntm_radiation_blaze"));
    public static final RegistryObject<EntityType<EntityPlasticBag>> PLASTIC_BAG = ENTITY_TYPES.register(
            "entity_plastic_bag", () -> EntityType.Builder.of(EntityPlasticBag::new, MobCategory.WATER_CREATURE)
                    .sized(0.45F, 0.45F).clientTrackingRange(MOB_TRACKING)
                    .updateInterval(MOB_UPDATE).build("entity_plastic_bag"));
    public static final RegistryObject<EntityType<EntityUndeadSoldier>> UNDEAD_SOLDIER = ENTITY_TYPES.register(
            "entity_ntm_undead_soldier", () -> EntityType.Builder.of(EntityUndeadSoldier::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.8F).clientTrackingRange(MOB_TRACKING)
                    .updateInterval(MOB_UPDATE).build("entity_ntm_undead_soldier"));
    public static final RegistryObject<EntityType<EntityGhost>> GHOST = ENTITY_TYPES.register(
            "entity_ntm_ghost", () -> EntityType.Builder.of(EntityGhost::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.8F).clientTrackingRange(LONG_TRACKING)
                    .updateInterval(1).build("entity_ntm_ghost"));
    public static final RegistryObject<EntityType<EntityMass>> MASS = ENTITY_TYPES.register(
            "entity_mass", () -> EntityType.Builder.of(EntityMass::new, MobCategory.MONSTER)
                    .sized(3.0F, 3.0F).clientTrackingRange(LONG_TRACKING)
                    .updateInterval(1).build("entity_mass"));
    public static final RegistryObject<EntityType<EntitySiegeLaser>> SIEGE_LASER = ENTITY_TYPES.register(
            "entity_ntm_siege_laser", () -> EntityType.Builder.<EntitySiegeLaser>of(
                    EntitySiegeLaser::new, MobCategory.MISC).sized(0.25F, 0.25F)
                    .clientTrackingRange(LONG_TRACKING).updateInterval(1).build("entity_ntm_siege_laser"));
    public static final RegistryObject<EntityType<EntityHunterChopper>> HUNTER_CHOPPER = ENTITY_TYPES.register(
            "entity_mob_hunter_chopper", () -> EntityType.Builder.of(EntityHunterChopper::new, MobCategory.MONSTER)
                    .sized(8.25F, 3.0F).fireImmune().clientTrackingRange(MOB_TRACKING)
                    .updateInterval(MOB_UPDATE).build("entity_mob_hunter_chopper"));
    public static final RegistryObject<EntityType<EntityUFO>> UFO = ENTITY_TYPES.register(
            "entity_ntm_ufo", () -> EntityType.Builder.of(EntityUFO::new, MobCategory.MONSTER)
                    .sized(15.0F, 4.0F).fireImmune().clientTrackingRange(LONG_TRACKING)
                    .updateInterval(1).build("entity_ntm_ufo"));
    public static final RegistryObject<EntityType<EntityChopperMine>> CHOPPER_MINE = ENTITY_TYPES.register(
            "entity_chopper_mine", () -> EntityType.Builder.<EntityChopperMine>of(
                    EntityChopperMine::new, MobCategory.MISC).sized(12.0F, 12.0F)
                    .clientTrackingRange(LONG_TRACKING).updateInterval(1).build("entity_chopper_mine"));
    public static final RegistryObject<EntityType<EntityBoxcar>> BOXCAR = ENTITY_TYPES.register(
            "entity_boxcar", () -> EntityType.Builder.<EntityBoxcar>of(EntityBoxcar::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).fireImmune().clientTrackingRange(LONG_TRACKING)
                    .updateInterval(1).build("entity_boxcar"));
    public static final RegistryObject<EntityType<EntityTorpedo>> TORPEDO = ENTITY_TYPES.register(
            "entity_torpedo", () -> EntityType.Builder.<EntityTorpedo>of(EntityTorpedo::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).fireImmune().clientTrackingRange(LONG_TRACKING)
                    .updateInterval(1).build("entity_torpedo"));
    public static final RegistryObject<EntityType<EntityDuchessGambit>> DUCHESS_GAMBIT = ENTITY_TYPES.register(
            "entity_duchessgambit", () -> EntityType.Builder.<EntityDuchessGambit>of(
                    EntityDuchessGambit::new, MobCategory.MISC).sized(0.25F, 0.25F).fireImmune()
                    .clientTrackingRange(LONG_TRACKING).updateInterval(1).build("entity_duchessgambit"));

    private static final List<RegistryObject<Item>> SPAWN_EGGS = new ArrayList<>();
    public static final RegistryObject<Item> MASK_MAN_SPAWN_EGG = egg("mask_man_spawn_egg", MASK_MAN, 0x818572, 0xC7C1B7);
    public static final RegistryObject<Item> DUCK_SPAWN_EGG = egg("duck_spawn_egg", DUCK, 0xd0d0d0, 0xFFBF00);
    public static final RegistryObject<Item> ELDER_ONE_SPAWN_EGG = egg("elder_one_spawn_egg", QUACKOS, 0xd0d0d0, 0xFFBF00);
    public static final RegistryObject<Item> PIGEON_SPAWN_EGG = egg("pigeon_spawn_egg", PIGEON, 0xC8C9CD, 0x858894);
    public static final RegistryObject<Item> FBI_SPAWN_EGG = egg("fbi_spawn_egg", FBI, 0x008000, 0x404040);
    public static final RegistryObject<Item> FBI_DRONE_SPAWN_EGG = egg("fbi_drone_spawn_egg", FBI_DRONE, 0x008000, 0x404040);
    public static final RegistryObject<Item> RADIATION_BLAZE_SPAWN_EGG =
            egg("radiation_blaze_spawn_egg", RAD_BEAST, 0x303030, 0x008000);
    public static final RegistryObject<Item> PLASTIC_BAG_SPAWN_EGG =
            egg("plastic_bag_spawn_egg", PLASTIC_BAG, 0xd0d0d0, 0x808080);
    public static final RegistryObject<Item> UNDEAD_SOLDIER_SPAWN_EGG =
            egg("undead_soldier_spawn_egg", UNDEAD_SOLDIER, 0x749F30, 0x6C5B44);
    public static final RegistryObject<Item> HUNTER_CHOPPER_SPAWN_EGG =
            egg("hunter_chopper_spawn_egg", HUNTER_CHOPPER, 0x000020, 0x2D2D72);

    /** {@code ModItems.spawn_duck} (max stack 16). */
    public static final RegistryObject<Item> SPAWN_DUCK = ITEMS.register("spawn_duck",
            () -> new ItemSpawnMob(ItemSpawnMob.Kind.DUCK));

    private static boolean registered;

    private Mob2Registration() { }

    private static <T extends net.minecraft.world.entity.Mob> RegistryObject<Item> egg(
            String id, RegistryObject<EntityType<T>> type, int primary, int secondary) {
        RegistryObject<Item> item = ITEMS.register(id,
                () -> new ForgeSpawnEggItem(type, primary, secondary, new Item.Properties()));
        SPAWN_EGGS.add(item);
        return item;
    }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ENTITY_TYPES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(Mob2Registration::onAttributes);
        modBus.addListener(Mob2Registration::onCommonSetup);
        modBus.addListener(Mob2Registration::addCreativeItems);
    }

    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(MASK_MAN.get(), EntityMaskMan.createAttributes().build());
        event.put(DUCK.get(), EntityDuck.createAttributes().build());
        event.put(QUACKOS.get(), EntityQuackos.createAttributes().build());
        event.put(PIGEON.get(), EntityPigeon.createAttributes().build());
        event.put(FBI.get(), EntityFBI.createAttributes().build());
        event.put(FBI_DRONE.get(), EntityFBIDrone.createAttributes().build());
        event.put(RAD_BEAST.get(), EntityRADBeast.createAttributes().build());
        event.put(PLASTIC_BAG.get(), EntityPlasticBag.createAttributes().build());
        event.put(UNDEAD_SOLDIER.get(), EntityUndeadSoldier.createAttributes().build());
        event.put(GHOST.get(), EntityGhost.createAttributes().build());
        event.put(MASS.get(), EntityMass.createAttributes().build());
        event.put(HUNTER_CHOPPER.get(), EntityHunterChopper.createAttributes().build());
        event.put(UFO.get(), EntityUFO.createAttributes().build());
    }

    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            SpawnPlacements.register(MASK_MAN.get(), SpawnPlacements.Type.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EntityMaskMan::checkMaskmanSpawnRules);
            SpawnPlacements.register(FBI.get(), SpawnPlacements.Type.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EntityFBI::checkFbiSpawnRules);
            SpawnPlacements.register(RAD_BEAST.get(), SpawnPlacements.Type.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (type, level, spawnType, pos, random) -> level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL);
            SpawnPlacements.register(PLASTIC_BAG.get(), SpawnPlacements.Type.IN_WATER,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EntityPlasticBag::checkPlasticBagSpawnRules);
            SpawnPlacements.register(PIGEON.get(), SpawnPlacements.Type.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EntityPigeon::checkPigeonSpawnRules);
            SpawnPlacements.register(UNDEAD_SOLDIER.get(), SpawnPlacements.Type.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EntityUndeadSoldier::checkSoldierSpawnRules);
            SpawnPlacements.register(FBI_DRONE.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (type, level, spawnType, pos, random) -> level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL);
            SpawnPlacements.register(DUCK.get(), SpawnPlacements.Type.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (type, level, spawnType, pos, random) -> true);
            SpawnPlacements.register(QUACKOS.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (type, level, spawnType, pos, random) -> true);
            SpawnPlacements.register(HUNTER_CHOPPER.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (type, level, spawnType, pos, random) -> level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL);
            SpawnPlacements.register(UFO.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (type, level, spawnType, pos, random) -> level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL);
            SpawnPlacements.register(GHOST.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (type, level, spawnType, pos, random) -> true);
            SpawnPlacements.register(MASS.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (type, level, spawnType, pos, random) -> true);
        });
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            SPAWN_EGGS.forEach(event::accept);
            event.accept(SPAWN_DUCK);
        }
    }

    public static List<RegistryObject<Item>> spawnEggs() {
        return new ArrayList<>(SPAWN_EGGS);
    }

    /** Helper for the spawn item and tests. */
    public static Level levelOf(net.minecraft.world.entity.Entity entity) {
        return entity.level();
    }
}
