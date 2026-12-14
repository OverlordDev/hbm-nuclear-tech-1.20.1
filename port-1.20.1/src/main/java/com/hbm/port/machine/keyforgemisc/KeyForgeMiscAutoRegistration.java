package com.hbm.port.machine.keyforgemisc;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Mod-bus subscriber that wires {@link KeyForgeMiscRegistration} into a build where
 * {@code HbmPort} does not call it. The event fires after mod construction and before the registry
 * events, so the deferred registers still see every {@code RegisterEvent}; the registration guard
 * makes the explicit merge call harmless.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class KeyForgeMiscAutoRegistration {
    private KeyForgeMiscAutoRegistration() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        KeyForgeMiscRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
