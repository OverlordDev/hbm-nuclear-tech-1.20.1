package com.hbm.port.machine.converters;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Self-registration of the converter slice on the mod bus, so the slice works while {@code HbmPort}
 * is still merge-owned. {@code HbmPort} does not call {@link ConverterRegistration}; when it does,
 * the guard in {@code register} turns the extra call into a no-op and this listener stays harmless.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ConverterAutoRegistration {
    private ConverterAutoRegistration() { }

    @SubscribeEvent
    public static void construct(FMLConstructModEvent event) {
        ConverterRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
