package com.hbm.port.entity.drone;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.drone.ItemDrone.Kind;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
 * Registration of the two drone entities and the five {@code ItemDrone} variants.
 *
 * <p>Entity ids are the original {@code EntityMappings} names ({@code entity_delivery_drone},
 * {@code entity_request_drone}); both were registered there with tracking range 250, here 15
 * chunks like the other ported entities. The original items had no spawn eggs, so none are
 * registered. {@code HbmPort} is merge-owned and is not edited: this class self-registers from
 * {@link FMLConstructModEvent} and also exposes {@link #register(IEventBus)}; the guard makes a
 * second call harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class DroneEntityRegistration {
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);

    private static final int TRACKING_CHUNKS = 250 / 16;

    /** {@code EntityMappings}: {@code addEntity(EntityDeliveryDrone.class, "entity_delivery_drone", 250, false)}. */
    public static final RegistryObject<EntityType<EntityDeliveryDrone>> DELIVERY = ENTITY_TYPES.register(
            "entity_delivery_drone", () -> EntityType.Builder.<EntityDeliveryDrone>of(
                    EntityDeliveryDrone::new, MobCategory.MISC)
                    .sized(0.75F, 0.75F).clientTrackingRange(TRACKING_CHUNKS).updateInterval(1)
                    .build("entity_delivery_drone"));

    /** {@code EntityMappings}: {@code addEntity(EntityRequestDrone.class, "entity_request_drone", 250, false)}. */
    public static final RegistryObject<EntityType<EntityRequestDrone>> REQUEST = ENTITY_TYPES.register(
            "entity_request_drone", () -> EntityType.Builder.<EntityRequestDrone>of(
                    EntityRequestDrone::new, MobCategory.MISC)
                    .sized(0.75F, 0.75F).clientTrackingRange(TRACKING_CHUNKS).updateInterval(1)
                    .build("entity_request_drone"));

    /** The five {@code ModItems.drone} metadata variants in {@code EnumDroneType} order. */
    public static final List<RegistryObject<Item>> DRONES = List.of(
            ITEMS.register(Kind.PATROL.id, () -> new ItemDrone(Kind.PATROL)),
            ITEMS.register(Kind.PATROL_CHUNKLOADING.id, () -> new ItemDrone(Kind.PATROL_CHUNKLOADING)),
            ITEMS.register(Kind.PATROL_EXPRESS.id, () -> new ItemDrone(Kind.PATROL_EXPRESS)),
            ITEMS.register(Kind.PATROL_EXPRESS_CHUNKLOADING.id, () -> new ItemDrone(Kind.PATROL_EXPRESS_CHUNKLOADING)),
            ITEMS.register(Kind.REQUEST.id, () -> new ItemDrone(Kind.REQUEST)));

    private static boolean registered;

    private DroneEntityRegistration() { }

    /** Self-registration for this isolated worktree; covered by the guard if the merge also calls {@link #register(IEventBus)}. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ENTITY_TYPES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(DroneEntityRegistration::addCreativeItems);
    }

    /** The drone item stack for an original {@code EnumDroneType} metadata value. */
    public static ItemStack droneStack(int meta) {
        int clamped = Math.max(0, Math.min(meta, DRONES.size() - 1));
        return new ItemStack(DRONES.get(clamped).get());
    }

    /** The {@code REQUEST} drone item stack (original metadata 4). */
    public static ItemStack requestStack() {
        return droneStack(Kind.REQUEST.meta());
    }

    public static Item item(Kind kind) {
        return DRONES.get(kind.meta()).get();
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) DRONES.forEach(event::accept);
    }
}
