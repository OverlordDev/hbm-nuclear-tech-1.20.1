package com.hbm.port.overlay;

import com.hbm.port.HbmPort;
import com.hbm.port.client.overlay.LookOverlayClient;
import com.hbm.port.client.placement.PlacementPreviewClient;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Wiring for the look-overlay / inform HUD system. Registers the {@code hbm:overlay}
 * inform channel and, on the client only, the crosshair renderer through an explicit
 * {@code MinecraftForge.EVENT_BUS.addListener} call inside {@link LookOverlayClient}.
 *
 * <p>{@link HbmPort} calls {@link #register(IEventBus)} from its constructor.</p>
 */
public final class OverlayRegistration {
    private static boolean registered;

    private OverlayRegistration() { }

    /** Explicit entry point for the merge; safe to call twice. */
    public static synchronized void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        InformNetwork.register();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            LookOverlayClient.register();
            PlacementPreviewClient.register();
        }
    }

    public static boolean isRegistered() {
        return registered;
    }
}
