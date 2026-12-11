package com.hbm.port.energy;

import com.hbm.port.HbmPort;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge-bus side of the power network, the direct port of the original
 * {@code ModEventHandler.onServerTick} block that called
 * {@code UniNodespace.updateNodespace()} on {@code ServerTickEvent.Phase.START}: the network is
 * updated before any machine ticks, once per server tick. There is deliberately no
 * {@code LevelTickEvent} handler.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class EnergyNodeEvents {
    private EnergyNodeEvents() { }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        MinecraftServer server = event.getServer();
        if (server != null) UniNodespace.updateNodespace(server);
    }

    /** Nodes are runtime-only: drop all static state together with the server. */
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        UniNodespace.clearAll();
    }
}
