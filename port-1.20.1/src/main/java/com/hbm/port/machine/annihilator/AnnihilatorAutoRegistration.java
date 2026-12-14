package com.hbm.port.machine.annihilator;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Self-registration of the slice: {@code HbmPort} is merge-owned and is not edited, so
 * {@link AnnihilatorRegistration#register} is called from {@code FMLConstructModEvent}, which fires
 * before the registry events. The guard makes a later explicit call from the merge harmless.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class AnnihilatorAutoRegistration {
    private AnnihilatorAutoRegistration() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        AnnihilatorRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
