package com.hbm.port.material.parts;

import com.hbm.port.HbmPort;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client-side {@code ItemColor} for the greyscale wire sprites, the 1.7.10 {@code ItemAutogen} tint. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PartsClient {
    private PartsClient() { }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register(PartsRegistration::tint, PartsRegistration.wireItems());
    }
}
