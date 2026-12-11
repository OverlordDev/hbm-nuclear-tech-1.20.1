package com.hbm.port.fluid;

import com.hbm.port.HbmPort;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge-bus side of the fluid network: the direct port of the original
 * {@code ModEventHandler.onServerTick} block that called {@code UniNodespace.updateNodespace()} on
 * {@code ServerTickEvent.Phase.START}, i.e. the network updates before any machine ticks. Energy
 * and fluid both run at {@code START}; the order between them is irrelevant because the networks
 * are independent. {@link FluidRegistration} is wired from {@code HbmPort}.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FluidNodeEvents {
    private FluidNodeEvents() { }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        MinecraftServer server = event.getServer();
        if (server != null) FluidNodespace.updateNodespace(server);
    }

    /** Nodes are runtime-only: drop all static state together with the server. */
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        FluidNodespace.clearAll();
    }
}
