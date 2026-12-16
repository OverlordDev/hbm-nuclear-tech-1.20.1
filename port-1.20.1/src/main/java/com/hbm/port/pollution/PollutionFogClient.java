package com.hbm.port.pollution;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/**
 * Client side of the soot fog: the handlers of the original {@code ModEventHandlerRenderer}
 * ({@code worldTick} smoothing, {@code thickenFog}, {@code tintFog}) on the 1.20.1 client events
 * {@link TickEvent.ClientTickEvent}, {@link ViewportEvent.RenderFog} and
 * {@link ViewportEvent.ComputeFogColor}. All numbers live in {@link PollutionFog}.
 *
 * <p>Registered explicitly (never through {@code @Mod.EventBusSubscriber}) from
 * {@link Pollution2Registration} on the client only, so this class is never loaded on a server.
 * The original biome-blend half of {@code tintFog} is not ported (no radiation fog blend
 * system); the water check of the original is kept: no soot tint inside water.</p>
 */
public final class PollutionFogClient {
    private static boolean registered;

    private PollutionFogClient() { }

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        MinecraftForge.EVENT_BUS.addListener(PollutionFogClient::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(PollutionFogClient::onRenderFog);
        MinecraftForge.EVENT_BUS.addListener(PollutionFogClient::onComputeFogColor);
    }

    private static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        PollutionFog.stepToward(PollutionFog.syncedSoot());
    }

    private static void onRenderFog(ViewportEvent.RenderFog event) {
        if (!PollutionFog.active()) return;
        event.setNearPlaneDistance(0F);
        event.setFarPlaneDistance(PollutionFog.fogDistance(event.getFarPlaneDistance(), PollutionFog.excess()));
        event.setCanceled(true);
    }

    private static void onComputeFogColor(ViewportEvent.ComputeFogColor event) {
        if (!PollutionFog.active()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            BlockPos cameraPos = BlockPos.containing(event.getCamera().getPosition());
            if (minecraft.level.getFluidState(cameraPos).getType() == Fluids.WATER) return;
        }
        float excess = PollutionFog.excess();
        event.setRed(PollutionFog.tinted(event.getRed(), excess));
        event.setGreen(PollutionFog.tinted(event.getGreen(), excess));
        event.setBlue(PollutionFog.tinted(event.getBlue(), excess));
    }
}
