package com.hbm.port.overlay;

import com.hbm.port.HbmPort;
import com.hbm.port.client.overlay.LookOverlayClient;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Wiring for the look-overlay / inform HUD system. Registers the {@code hbm:overlay}
 * inform channel and, on the client only, the crosshair renderer through an explicit
 * {@code MinecraftForge.EVENT_BUS.addListener} call inside {@link LookOverlayClient}.
 *
 * <p>{@code HbmPort} is not edited: {@link #onConstruct(FMLConstructModEvent)}
 * self-registers this slice on the mod bus for the isolated worktree, and the
 * {@code registered} guard makes the merge-time explicit
 * {@code OverlayRegistration.register(modBus)} call in {@code HbmPort} harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class OverlayRegistration {
    private static boolean registered;

    private OverlayRegistration() { }

    /** Self-registration for this isolated worktree; the merge call is covered by the guard. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    /** Explicit entry point for the merge; safe to call twice. */
    public static synchronized void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        InformNetwork.register();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            LookOverlayClient.register();
        }
    }

    public static boolean isRegistered() {
        return registered;
    }
}
