package com.hbm.port.machine.workshop;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Wires the workshop slice into the mod bus without touching {@code HbmPort.java}.
 *
 * <p>Forge injects {@code @Mod.EventBusSubscriber} classes while it builds the mod container, so
 * this listener is on the bus before the CONSTRUCT stage. {@link FMLConstructModEvent} is posted
 * during that stage, before the registry events, which is exactly where HbmPort's constructor
 * registers its own slices - so the deferred registers are added at the same point in the
 * lifecycle. The merge can replace this class with a direct
 * {@code WorkshopRegistration.register(modBus)} call in HbmPort if preferred.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class WorkshopBootstrap {
    private WorkshopBootstrap() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        WorkshopRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
