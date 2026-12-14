package com.hbm.port.machine.orbusprecass;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Calls {@link OrbusPrecassRegistration#register(IEventBus)} because this slice may not edit
 * {@code HbmPort}. The class is an automatic mod-bus subscriber, so Forge injects it while the mod
 * containers are built, before {@code FMLConstructModEvent} fires and therefore before any
 * registry event. The registration itself is idempotent, so a later direct call from {@code HbmPort}
 * stays a no-op.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class OrbusPrecassAutoRegistration {
    private OrbusPrecassAutoRegistration() { }

    @SubscribeEvent
    public static void construct(FMLConstructModEvent event) {
        OrbusPrecassRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
