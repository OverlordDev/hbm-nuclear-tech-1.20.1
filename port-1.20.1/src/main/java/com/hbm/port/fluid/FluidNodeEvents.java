package com.hbm.port.fluid;

import com.hbm.port.HbmPort;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Forge-bus side of the fluid network: the direct port of the original
 * {@code ModEventHandler.onServerTick} block that called {@code UniNodespace.updateNodespace()} on
 * {@code ServerTickEvent.Phase.START}, i.e. the network updates before any machine ticks. Energy
 * and fluid both run at {@code START}; the order between them is irrelevant because the networks
 * are independent.
 *
 * <p>The static initialiser is the stage-1 wiring for {@link FluidRegistration}. Forge loads every
 * {@code @Mod.EventBusSubscriber} class while the mod is being constructed, before the registry
 * events fire, so registering the deferred registers here is equivalent to a call from the mod
 * constructor. {@link FluidRegistration#register} is idempotent; once the merge adds the call to
 * {@code HbmPort}, this initialiser becomes a no-op.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FluidNodeEvents {
    static {
        FluidRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }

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
