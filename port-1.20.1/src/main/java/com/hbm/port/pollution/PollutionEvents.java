package com.hbm.port.pollution;

import com.hbm.port.HbmPort;
import com.hbm.port.config.HbmConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.level.BlockEvent;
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

    /** {@code PollutionHandler.decorateMob} (the original {@code LivingSpawnEvent} hook). */
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!HbmConfig.enablePollution()) return;
        if (event.getLevel().isClientSide()) return;
        if (event.getEntity() instanceof LivingEntity living) PollutionHandler.decorateMob(living);
    }

    /** {@code ModEventHandler.onBlockBreak}'s lead-from-blocks half. */
    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        PollutionHandler.applyLeadFromBlock(player, event.getPos().getX(), event.getPos().getY(), event.getPos().getZ());
    }

    /** The pollution slice of the original per-tick perma-sync packet (to the player only). */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (!PollutionSyncNetwork.isRegistered()) return;
        PollutionSyncNetwork.send(player, PollutionHandler.pollutionAt(player));
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        spreadTimer = 0;
    }

    private PollutionEvents() { }
}
