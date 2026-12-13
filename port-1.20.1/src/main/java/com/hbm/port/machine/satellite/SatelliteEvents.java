package com.hbm.port.machine.satellite;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Registers the satellite/radar slice on the mod bus after mod construction, so {@code HbmPort}
 * (owned by the merge step) does not have to be edited. {@link SatelliteRegistration#register}
 * is still the explicit entry point and is safe to call twice.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class SatelliteEvents {
    private SatelliteEvents() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        SatelliteRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
