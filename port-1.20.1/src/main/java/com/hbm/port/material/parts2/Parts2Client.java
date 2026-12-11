package com.hbm.port.material.parts2;

import com.hbm.port.HbmPort;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client-side {@code ItemColor} for the shared bolt, cast plate, shell and dense gold wire sprites. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class Parts2Client {
    private Parts2Client() { }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register(Parts2Registration::tint, Parts2Registration.colourItems());
    }
}
