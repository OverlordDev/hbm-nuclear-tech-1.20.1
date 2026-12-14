package com.hbm.port.machine.turbinereformer;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Registers the slice from {@code FMLConstructModEvent}, which fires after mod construction and
 * before the registry events. {@code HbmPort} is not edited; the {@code registered} guard in
 * {@link TurbineReformerRegistration#register} makes a later explicit call from the merge harmless.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class TurbineReformerAutoRegistration {
    private TurbineReformerAutoRegistration() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        TurbineReformerRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
