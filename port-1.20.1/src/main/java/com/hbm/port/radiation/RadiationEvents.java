package com.hbm.port.radiation;

import com.hbm.port.config.HbmConfig;

import com.hbm.port.HbmPort;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge-bus side of the radiation slice.
 *
 * <p>{@code ChunkRadiationManager} ran {@code updateSystem()} every 20 server ticks at the end of
 * the server tick; the same cadence is kept here. Entity ticks are the port of
 * {@code EntityEffectHandler.onUpdate}. The capability is attached to every living entity so the
 * storage survives entity save/load the way {@code HbmLivingProps} did.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RadiationEvents {
    private static final ResourceLocation CAPABILITY_ID = new ResourceLocation(HbmPort.MOD_ID, "radiation");
    private static int chunkTimer;

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!HbmConfig.enableChunkRads()) {
            chunkTimer = 0;
            return;
        }
        if (++chunkTimer < 20) return;
        chunkTimer = 0;
        for (ServerLevel level : event.getServer().getAllLevels()) RadiationData.tick(level);
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        EntityRadiationHandler.tick(entity);
    }

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof LivingEntity) {
            event.addCapability(CAPABILITY_ID, new EntityRadiation());
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        chunkTimer = 0;
    }

    private RadiationEvents() { }
}
