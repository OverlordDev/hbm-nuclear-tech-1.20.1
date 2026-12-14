package com.hbm.port.machine.satellite;

import com.hbm.port.HbmPort;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge-bus side of the satellite effects, the port of the per-world satellite loop of
 * {@code ModEventHandler.onWorldTick}:
 *
 * <pre>
 *   SatelliteDetector.updateSystem(world);
 *   for(SatelliteBase sat : SatelliteSavedData.getData(world).sats.values()) {
 *       sat.onUpdateTick(world);
 *       if(sat.isDirty) { sat.isDirty = false; dirty = true; }
 *   }
 *   if(dirty) dat.markDirty();
 * </pre>
 *
 * <p>The original ran this on the START phase of every world tick; the port uses
 * {@link TickEvent.LevelTickEvent} with the same phase, one call per server level. {@code isDirty}
 * is the original "force a save" flag the miners and the science probe use.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SatelliteFxEvents {
    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !(event.level instanceof ServerLevel level)) return;
        tickLevel(level);
    }

    /** One original world-tick satellite pass; public so the game tests can drive it directly. */
    public static void tickLevel(ServerLevel level) {
        SatelliteDetector.updateSystem(level);
        SatelliteSavedData data = SatelliteSavedData.get(level);

        boolean dirty = false;
        for (SatelliteBase satellite : data.sats.values()) {
            satellite.onUpdateTick(level);
            if (satellite.isDirty) {
                satellite.isDirty = false;
                dirty = true;
            }
        }
        if (dirty) data.setDirty();
    }

    private SatelliteFxEvents() { }
}
