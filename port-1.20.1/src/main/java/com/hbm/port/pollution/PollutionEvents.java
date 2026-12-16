package com.hbm.port.pollution;

import com.hbm.port.HbmPort;
import com.hbm.port.config.HbmConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge-bus side of the pollution slice, the port of {@code PollutionHandler.updateSystem},
 * {@code handleWorldDestruction} and the {@code handlePollution} call in
 * {@code EntityEffectHandler.onUpdate}.
 *
 * <p>The original ran the destruction pass on every server tick end and the spread/decay pass
 * every 60 ticks, for every world. The same cadence is kept here. The entity effect is applied
 * on the original 60-tick gate.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PollutionEvents {
    private static int spreadTimer;

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!HbmConfig.enablePollution()) {
            spreadTimer = 0;
            return;
        }
        for (ServerLevel level : event.getServer().getAllLevels()) PollutionHandler.handleWorldDestruction(level);

        if (++spreadTimer < PollutionHandler.SPREAD_INTERVAL) return;
        spreadTimer = 0;
        for (ServerLevel level : event.getServer().getAllLevels()) PollutionHandler.spread(level);
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        if (!HbmConfig.enablePollution()) return;
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || entity.tickCount % 60 != 0) return;
        PollutionHandler.applyEntityEffects(entity);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        spreadTimer = 0;
    }

    private PollutionEvents() { }
}
