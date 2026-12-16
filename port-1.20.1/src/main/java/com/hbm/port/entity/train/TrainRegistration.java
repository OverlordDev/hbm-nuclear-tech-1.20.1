package com.hbm.port.entity.train;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.train.ItemTrain.EnumTrainType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the train system from {@code EntityMappings} / {@code ModItems}:
 * {@code entity_ntm_cargo_tram} and {@code entity_ntm_cargo_tram_trailer} plus the
 * seat/bounding dummies (all tracking range 250, update interval 1, originally with
 * velocity updates disabled), the flattened {@code train} item variants and the
 * {@code coupling_tool}. The original train items had a null creative tab and no
 * recipe; the coupling tool sat in the consumables tab (here tools-and-utilities).
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: this class self-registers from
 * {@link FMLConstructModEvent} and also exposes {@link #register(IEventBus)}; the guard
 * makes a second (merge) call harmless. Merge call: {@code TrainRegistration.register(modBus);}
 * in {@code HbmPort}'s mod-bus setup.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class TrainRegistration {
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    private static final int TRACKING_CHUNKS = 250 / 16;

    public static final RegistryObject<EntityType<TrainCargoTram>> CARGO_TRAM = ENTITY_TYPES.register(
            "entity_ntm_cargo_tram", () -> EntityType.Builder.<TrainCargoTram>of(TrainCargoTram::new, MobCategory.MISC)
                    .sized(5.0F, 2.0F).clientTrackingRange(TRACKING_CHUNKS).updateInterval(1)
                    .build("entity_ntm_cargo_tram"));
    public static final RegistryObject<EntityType<TrainCargoTramTrailer>> CARGO_TRAM_TRAILER = ENTITY_TYPES.register(
            "entity_ntm_cargo_tram_trailer", () -> EntityType.Builder.<TrainCargoTramTrailer>of(
                    TrainCargoTramTrailer::new, MobCategory.MISC)
                    .sized(5.0F, 2.0F).clientTrackingRange(TRACKING_CHUNKS).updateInterval(1)
                    .build("entity_ntm_cargo_tram_trailer"));
    public static final RegistryObject<EntityType<EntityRailCarRidable.SeatDummyEntity>> SEAT_DUMMY = ENTITY_TYPES.register(
            "entity_ntm_seat_dummy", () -> EntityType.Builder.<EntityRailCarRidable.SeatDummyEntity>of(
                    EntityRailCarRidable.SeatDummyEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.1F).clientTrackingRange(TRACKING_CHUNKS).updateInterval(1)
                    .build("entity_ntm_seat_dummy"));
    public static final RegistryObject<EntityType<EntityRailCarBase.BoundingBoxDummyEntity>> BOUNDING_DUMMY = ENTITY_TYPES.register(
            "entity_ntm_bounding_dummy", () -> EntityType.Builder.<EntityRailCarBase.BoundingBoxDummyEntity>of(
                    EntityRailCarBase.BoundingBoxDummyEntity::new, MobCategory.MISC)
                    .sized(2.0F, 1.0F).clientTrackingRange(TRACKING_CHUNKS).updateInterval(1)
                    .build("entity_ntm_bounding_dummy"));

    /** {@code ModItems.train} metadata 0 ({@code CARGO_TRAM}); unsuffixed id kept, no creative tab, no recipe. */
    public static final RegistryObject<Item> TRAIN = ITEMS.register("train",
            () -> new ItemTrain(EnumTrainType.CARGO_TRAM));
    /** {@code ModItems.train} metadata 1 ({@code CARGO_TRAM_TRAILER}). */
    public static final RegistryObject<Item> TRAIN_CARGO_TRAM_TRAILER = ITEMS.register("train_cargo_tram_trailer",
            () -> new ItemTrain(EnumTrainType.CARGO_TRAM_TRAILER));
    /** {@code ModItems.coupling_tool}: plain tool, stack size 1, no recipe. */
    public static final RegistryObject<Item> COUPLING_TOOL = ITEMS.register("coupling_tool",
            ItemCouplingTool::new);

    public static final RegistryObject<MenuType<TrainCargoTramMenu>> CARGO_TRAM_MENU = MENUS.register(
            "train_cargo_tram", () -> IForgeMenuType.create(
                    (id, inventory, buf) -> TrainCargoTramMenu.fromEntity(id, inventory, buf.readVarInt())));
    public static final RegistryObject<MenuType<TrainCargoTramTrailerMenu>> CARGO_TRAM_TRAILER_MENU = MENUS.register(
            "train_cargo_tram_trailer", () -> IForgeMenuType.create(
                    (id, inventory, buf) -> TrainCargoTramTrailerMenu.fromEntity(id, inventory, buf.readVarInt())));

    private static boolean registered;

    private TrainRegistration() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ENTITY_TYPES.register(modBus);
        ITEMS.register(modBus);
        MENUS.register(modBus);
        TrainNetwork.register();
        modBus.addListener(TrainRegistration::addCreativeItems);
        modBus.addListener(TrainRegistration::clientSetup);
    }

    public static Item trainItem(EnumTrainType type) {
        return (type == EnumTrainType.CARGO_TRAM_TRAILER ? TRAIN_CARGO_TRAM_TRAILER : TRAIN).get();
    }

    public static ItemStack trainStack(EnumTrainType type) {
        return new ItemStack(trainItem(type));
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(COUPLING_TOOL);
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> com.hbm.port.entity.train.client.TrainClient.registerScreens());
    }
}
