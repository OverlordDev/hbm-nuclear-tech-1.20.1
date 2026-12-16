package com.hbm.port.entity.fx;

import com.hbm.port.HbmPort;
import com.hbm.port.missile.AbmMissileEntity;
import com.hbm.port.missile.MissileEntity;
import com.hbm.port.missile.MissileItem;
import com.hbm.port.missile.MissileSpecialType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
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
 * Registration of the fxentities1 slice: the ten special missile profiles (their original
 * {@code entity_missile_*} entity ids and four missing missile items) and all original effect /
 * projectile entities. Self-registers from {@link FMLConstructModEvent}; the merge call is the
 * guarded {@link #register(IEventBus)}.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class FxEntityRegistration {
    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);

    /* ------------------------------------------------------------------ missile entities */
    /** {@code entity_missile_anti}: the ABM interceptor. */
    public static final RegistryObject<EntityType<AbmMissileEntity>> ABM = ENTITIES.register("entity_missile_anti",
            () -> EntityType.Builder.<AbmMissileEntity>of(AbmMissileEntity::new, MobCategory.MISC)
                    .sized(1.5F, 1.5F).fireImmune().clientTrackingRange(64).updateInterval(1)
                    .build("entity_missile_anti"));
    public static final RegistryObject<EntityType<MissileEntity>> MISSILE_EMP = missile("entity_missile_emp");
    public static final RegistryObject<EntityType<MissileEntity>> MISSILE_EMP_STRONG = missile("entity_missile_emp_strong");
    public static final RegistryObject<EntityType<MissileEntity>> MISSILE_TAINT = missile("entity_missile_taint");
    public static final RegistryObject<EntityType<MissileEntity>> MISSILE_MICRONUCLEAR = missile("entity_missile_micronuclear");
    public static final RegistryObject<EntityType<MissileEntity>> MISSILE_BLACKHOLE = missile("entity_missile_blackhole");
    public static final RegistryObject<EntityType<MissileEntity>> MISSILE_SCHRABIDIUM = missile("entity_missile_schrabidium");
    public static final RegistryObject<EntityType<MissileEntity>> MISSILE_STEALTH = missile("entity_missile_stealth");
    public static final RegistryObject<EntityType<MissileEntity>> MISSILE_SHUTTLE = missile("entity_missile_shuttle");
    public static final RegistryObject<EntityType<MissileEntity>> MISSILE_DOOMSDAY_RUSTED = missile("entity_missile_doomsday_rusted");

    /* ------------------------------------------------------------------ missile items */
    public static final RegistryObject<Item> ITEM_MISSILE_ANTI_BALLISTIC = ITEMS.register("missile_anti_ballistic",
            () -> new MissileItem(MissileSpecialType.ANTI_BALLISTIC));
    public static final RegistryObject<Item> ITEM_MISSILE_EMP_STRONG = ITEMS.register("missile_emp_strong",
            () -> new MissileItem(MissileSpecialType.EMP_STRONG));
    public static final RegistryObject<Item> ITEM_MISSILE_STEALTH = ITEMS.register("missile_stealth",
            () -> new MissileItem(MissileSpecialType.STEALTH));
    public static final RegistryObject<Item> ITEM_MISSILE_SHUTTLE = ITEMS.register("missile_shuttle",
            () -> new MissileItem(MissileSpecialType.SHUTTLE));

    /* ------------------------------------------------------------------ Tom family */
    public static final RegistryObject<EntityType<TomEntity>> TOM = ENTITIES.register("entity_tom_the_moonstone",
            () -> EntityType.Builder.<TomEntity>of(TomEntity::new, MobCategory.MISC).sized(1F, 4F).fireImmune()
                    .clientTrackingRange(64).updateInterval(10).build("entity_tom_the_moonstone"));
    public static final RegistryObject<EntityType<TomBlastEntity>> TOM_BLAST = ENTITIES.register("entity_tom_bust",
            () -> EntityType.Builder.<TomBlastEntity>of(TomBlastEntity::new, MobCategory.MISC).sized(1F, 1F).fireImmune()
                    .clientTrackingRange(64).updateInterval(10).build("entity_tom_bust"));
    public static final RegistryObject<EntityType<CloudTomEntity>> CLOUD_TOM = ENTITIES.register("entity_moonstone_blast",
            () -> EntityType.Builder.<CloudTomEntity>of(CloudTomEntity::new, MobCategory.MISC).sized(20F, 40F).fireImmune()
                    .clientTrackingRange(64).updateInterval(10).build("entity_moonstone_blast"));

    /* ------------------------------------------------------------------ orbital / black hole family */
    public static final RegistryObject<EntityType<OrbitalLaserEntity>> ORBITAL_LASER = ENTITIES.register("entity_orbital_laser",
            () -> EntityType.Builder.<OrbitalLaserEntity>of(OrbitalLaserEntity::new, MobCategory.MISC).sized(1F, 1F)
                    .fireImmune().clientTrackingRange(64).updateInterval(10).build("entity_orbital_laser"));
    public static final RegistryObject<EntityType<BlackHoleEntity>> BLACKHOLE = ENTITIES.register("entity_black_hole",
            () -> EntityType.Builder.<BlackHoleEntity>of(BlackHoleEntity::new, MobCategory.MISC).sized(1F, 1F)
                    .fireImmune().clientTrackingRange(16).updateInterval(1).build("entity_black_hole"));
    public static final RegistryObject<EntityType<VortexEntity>> VORTEX = ENTITIES.register("entity_vortex",
            () -> EntityType.Builder.<VortexEntity>of(VortexEntity::new, MobCategory.MISC).sized(1F, 1F)
                    .fireImmune().clientTrackingRange(16).updateInterval(1).build("entity_vortex"));
    public static final RegistryObject<EntityType<RagingVortexEntity>> RAGING_VORTEX = ENTITIES.register("entity_raging_vortex",
            () -> EntityType.Builder.<RagingVortexEntity>of(RagingVortexEntity::new, MobCategory.MISC).sized(1F, 1F)
                    .fireImmune().clientTrackingRange(16).updateInterval(1).build("entity_raging_vortex"));
    public static final RegistryObject<EntityType<QuasarEntity>> QUASAR = ENTITIES.register("entity_digamma_quasar",
            () -> EntityType.Builder.<QuasarEntity>of(QuasarEntity::new, MobCategory.MISC).sized(1F, 1F)
                    .fireImmune().clientTrackingRange(16).updateInterval(1).build("entity_digamma_quasar"));
    public static final RegistryObject<EntityType<SpearEntity>> SPEAR = ENTITIES.register("entity_digamma_spear",
            () -> EntityType.Builder.<SpearEntity>of(SpearEntity::new, MobCategory.MISC).sized(2F, 10F)
                    .fireImmune().clientTrackingRange(64).updateInterval(10).build("entity_digamma_spear"));

    /* ------------------------------------------------------------------ particle clouds */
    public static final RegistryObject<EntityType<ChlorineFxEntity>> CHLORINE_FX = ENTITIES.register("entity_chlorine_fx",
            () -> cloud(ChlorineFxEntity::new, "entity_chlorine_fx"));
    public static final RegistryObject<EntityType<PinkCloudFxEntity>> PINK_CLOUD_FX = ENTITIES.register("entity_pink_cloud_fx",
            () -> cloud(PinkCloudFxEntity::new, "entity_pink_cloud_fx"));
    public static final RegistryObject<EntityType<CloudFxEntity>> CLOUD_FX = ENTITIES.register("entity_cloud_fx",
            () -> cloud(CloudFxEntity::new, "entity_cloud_fx"));
    public static final RegistryObject<EntityType<OrangeFxEntity>> ORANGE_FX = ENTITIES.register("entity_agent_orange",
            () -> cloud(OrangeFxEntity::new, "entity_agent_orange"));
    public static final RegistryObject<EntityType<FogFxEntity>> FOG_FX = ENTITIES.register("entity_nuclear_fog",
            () -> cloud(FogFxEntity::new, "entity_nuclear_fog"));

    /* ------------------------------------------------------------------ projectiles / debris / items */
    public static final RegistryObject<EntityType<BombletZetaEntity>> ZETA = ENTITIES.register("entity_zeta",
            () -> EntityType.Builder.<BombletZetaEntity>of(BombletZetaEntity::new, MobCategory.MISC).sized(0.25F, 0.25F)
                    .fireImmune().clientTrackingRange(64).updateInterval(1).build("entity_zeta"));
    public static final RegistryObject<EntityType<ChopperMineEntity>> CHOPPER_MINE = ENTITIES.register("entity_chopper_mine",
            () -> EntityType.Builder.<ChopperMineEntity>of(ChopperMineEntity::new, MobCategory.MISC).sized(12F, 12F)
                    .fireImmune().clientTrackingRange(64).updateInterval(10).build("entity_chopper_mine"));
    public static final RegistryObject<EntityType<BurningFoeqEntity>> BURNING_FOEQ = ENTITIES.register("entity_burning_foeq",
            () -> EntityType.Builder.<BurningFoeqEntity>of(BurningFoeqEntity::new, MobCategory.MISC).sized(0.25F, 0.25F)
                    .fireImmune().clientTrackingRange(64).updateInterval(1).build("entity_burning_foeq"));
    public static final RegistryObject<EntityType<EmpLogicEntity>> EMP_LOGIC = ENTITIES.register("entity_emp_logic",
            () -> EntityType.Builder.<EmpLogicEntity>of(EmpLogicEntity::new, MobCategory.MISC).sized(1F, 1F)
                    .fireImmune().clientTrackingRange(64).updateInterval(10).build("entity_emp_logic"));
    public static final RegistryObject<EntityType<ZirnoxDebrisEntity>> ZIRNOX_DEBRIS = ENTITIES.register("entity_zirnox_debris",
            () -> EntityType.Builder.<ZirnoxDebrisEntity>of(ZirnoxDebrisEntity::new, MobCategory.MISC).sized(0.5F, 0.5F)
                    .fireImmune().clientTrackingRange(64).updateInterval(1).build("entity_zirnox_debris"));
    public static final RegistryObject<EntityType<FallingBuildingEntity>> BUILDING = ENTITIES.register("entity_falling_building",
            () -> EntityType.Builder.<FallingBuildingEntity>of(FallingBuildingEntity::new, MobCategory.MISC).sized(0.25F, 0.25F)
                    .fireImmune().clientTrackingRange(64).updateInterval(1).build("entity_falling_building"));
    public static final RegistryObject<EntityType<FallingBlockNtEntity>> FALLING_BLOCK_NT = ENTITIES.register("entity_falling_block_nt",
            () -> EntityType.Builder.<FallingBlockNtEntity>of(FallingBlockNtEntity::new, MobCategory.MISC).sized(0.98F, 0.98F)
                    .clientTrackingRange(64).updateInterval(1).build("entity_falling_block_nt"));
    public static final RegistryObject<EntityType<CoinEntity>> COIN = ENTITIES.register("entity_coin",
            () -> EntityType.Builder.<CoinEntity>of(CoinEntity::new, MobCategory.MISC).sized(1F, 1F)
                    .clientTrackingRange(64).updateInterval(1).build("entity_coin"));
    public static final RegistryObject<EntityType<WastePearlEntity>> WASTE_PEARL = ENTITIES.register("entity_waste_pearl",
            () -> EntityType.Builder.<WastePearlEntity>of(WastePearlEntity::new, MobCategory.MISC).sized(0.25F, 0.25F)
                    .clientTrackingRange(64).updateInterval(1).build("entity_waste_pearl"));
    public static final RegistryObject<EntityType<ItemWasteEntity>> ITEM_WASTE = ENTITIES.register("entity_item_waste",
            () -> EntityType.Builder.<ItemWasteEntity>of(ItemWasteEntity::new, MobCategory.MISC).sized(0.25F, 0.25F)
                    .clientTrackingRange(7).updateInterval(10).build("entity_item_waste"));
    public static final RegistryObject<EntityType<ItemBuoyantEntity>> ITEM_BUOYANT = ENTITIES.register("entity_item_buoyant",
            () -> EntityType.Builder.<ItemBuoyantEntity>of(ItemBuoyantEntity::new, MobCategory.MISC).sized(0.25F, 0.25F)
                    .clientTrackingRange(7).updateInterval(10).build("entity_item_buoyant"));
    public static final RegistryObject<EntityType<DisperserCanisterEntity>> DISPERSER = ENTITIES.register("entity_disperser",
            () -> EntityType.Builder.<DisperserCanisterEntity>of(DisperserCanisterEntity::new, MobCategory.MISC).sized(0.25F, 0.25F)
                    .clientTrackingRange(16).updateInterval(1).build("entity_disperser"));
    public static final RegistryObject<EntityType<CogEntity>> COG = ENTITIES.register("entity_stray_cog",
            () -> EntityType.Builder.<CogEntity>of(CogEntity::new, MobCategory.MISC).sized(1F, 1F)
                    .clientTrackingRange(64).updateInterval(1).build("entity_stray_cog"));
    public static final RegistryObject<EntityType<SawbladeEntity>> SAWBLADE = ENTITIES.register("entity_stray_saw",
            () -> EntityType.Builder.<SawbladeEntity>of(SawbladeEntity::new, MobCategory.MISC).sized(1F, 1F)
                    .clientTrackingRange(64).updateInterval(1).build("entity_stray_saw"));

    private static boolean bound;

    /**
     * Binds the dedicated original entity ids to their special missile profiles. Runs in common
     * setup because the registry objects are not present yet during mod construction.
     */
    static void bindTypes() {
        if (bound) return;
        bound = true;
        MissileEntity.bindType(MISSILE_EMP.get(), MissileSpecialType.EMP);
        MissileEntity.bindType(MISSILE_EMP_STRONG.get(), MissileSpecialType.EMP_STRONG);
        MissileEntity.bindType(MISSILE_TAINT.get(), MissileSpecialType.TAINT);
        MissileEntity.bindType(MISSILE_MICRONUCLEAR.get(), MissileSpecialType.MICRONUCLEAR);
        MissileEntity.bindType(MISSILE_BLACKHOLE.get(), MissileSpecialType.BLACKHOLE);
        MissileEntity.bindType(MISSILE_SCHRABIDIUM.get(), MissileSpecialType.SCHRABIDIUM);
        MissileEntity.bindType(MISSILE_STEALTH.get(), MissileSpecialType.STEALTH);
        MissileEntity.bindType(MISSILE_SHUTTLE.get(), MissileSpecialType.SHUTTLE);
        MissileEntity.bindType(MISSILE_DOOMSDAY_RUSTED.get(), MissileSpecialType.DOOMSDAY_RUSTED);
    }

    private static RegistryObject<EntityType<MissileEntity>> missile(String id) {
        return ENTITIES.register(id, () -> EntityType.Builder.<MissileEntity>of(MissileEntity::new, MobCategory.MISC)
                .sized(1.5F, 1.5F).fireImmune().clientTrackingRange(64).updateInterval(1).build(id));
    }

    private static <T extends ModFxEntity> EntityType<T> cloud(EntityType.EntityFactory<T> factory, String id) {
        return EntityType.Builder.of(factory, MobCategory.MISC).sized(0.2F, 0.2F)
                .clientTrackingRange(64).updateInterval(10).build(id);
    }

    private static boolean registered;

    private FxEntityRegistration() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        bindTypes();
    }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(FxEntityRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.COMBAT) return;
        event.accept(ITEM_MISSILE_ANTI_BALLISTIC);
        event.accept(ITEM_MISSILE_EMP_STRONG);
        event.accept(ITEM_MISSILE_STEALTH);
        event.accept(ITEM_MISSILE_SHUTTLE);
    }
}
