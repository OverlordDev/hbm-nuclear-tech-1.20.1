package com.hbm.port.machine.autosawicf;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Wires the autosaw slice without touching {@code HbmPort}: the mod bus subscriber runs on
 * {@code FMLConstructModEvent}, which fires after mod construction and before the registry events,
 * so {@link AutosawIcfRegistration#register} is always in time. The registration guard makes a
 * later explicit call from the merge step harmless.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class AutosawIcfAutoRegistration {
    private AutosawIcfAutoRegistration() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        AutosawIcfRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
