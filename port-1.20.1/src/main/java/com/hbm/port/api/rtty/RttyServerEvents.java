package com.hbm.port.api.rtty;

import com.hbm.port.HbmPort;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Original {@code ModEventHandler.onServerTick} START-phase call to
 * {@code RTTYSystem.updateBroadcastQueue()}: publishes every server level once per tick before
 * block entities tick, so a signal queued during tick N is readable during tick N+1.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RttyServerEvents {
    private RttyServerEvents() { }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        RTTYSystem.updateBroadcastQueue(event.getServer());
    }
}
