package com.hbm.port.machine.pyrocoker;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Self-registration of the pyro/coker slice.
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited, so this class subscribes to the
 * mod bus and calls {@link PyroCokerRegistration#register(net.minecraftforge.eventbus.api.IEventBus)}
 * from {@code FMLConstructModEvent}. That event fires after the mod constructor and before the
 * registry events, and the registration guard keeps a later explicit call from {@code HbmPort}
 * harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class PyroCokerAutoRegistration {
    private PyroCokerAutoRegistration() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        PyroCokerRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
