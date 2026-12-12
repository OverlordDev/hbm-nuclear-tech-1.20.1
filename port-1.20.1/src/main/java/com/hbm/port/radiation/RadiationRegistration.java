package com.hbm.port.radiation;

import com.hbm.port.HbmPort;
import com.hbm.port.material.medical.MedicalRegistration;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Mod-bus registration for the radiation slice: the entity radiation capability, the radiation
 * {@link MobEffect} and the two handheld meters.
 *
 * <p>HbmPort must not be edited by this slice, so the call is chained from
 * {@link com.hbm.port.material.hazmat.HazmatRegistration#register(IEventBus)}, which HbmPort
 * already invokes. The Forge-bus side lives in {@link RadiationEvents}.</p>
 *
 * <p>The radiation medical consumables depend on this slice's capability and radiation effect,
 * so {@link MedicalRegistration#register(IEventBus)} is chained from {@link #register(IEventBus)}
 * for the same reason.</p>
 */
public final class RadiationRegistration {
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, HbmPort.MOD_ID);

    public static final RegistryObject<Item> GEIGER_COUNTER =
            ITEMS.register("geiger_counter", GeigerCounterItem::new);
    public static final RegistryObject<Item> DOSIMETER =
            ITEMS.register("dosimeter", DosimeterItem::new);
    public static final RegistryObject<MobEffect> RADIATION_EFFECT =
            EFFECTS.register("radiation", RadiationMobEffect::new);

    private static boolean registered;

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        EFFECTS.register(modBus);
        modBus.addListener(RadiationRegistration::registerCapabilities);
        modBus.addListener(RadiationRegistration::addCreativeItems);
        MedicalRegistration.register(modBus);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.register(EntityRadiation.class);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(GEIGER_COUNTER);
            event.accept(DOSIMETER);
        }
    }

    private RadiationRegistration() { }
}
