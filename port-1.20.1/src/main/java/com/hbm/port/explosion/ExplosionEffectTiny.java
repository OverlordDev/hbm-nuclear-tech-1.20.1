package com.hbm.port.explosion;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/**
 * {@code ExplosionEffectTiny}: the tiny explosion sound at volume 15, pitch 1. The original
 * {@code vanillaExt} particle packet (one large-explode particle of size 1.5) becomes one vanilla
 * emitter particle.
 */
public class ExplosionEffectTiny implements IExplosionSFX {
    private static final SoundEvent TINY = SoundEvent.createVariableRangeEvent(
            new ResourceLocation("hbm:weapon.explosiontiny"));

    @Override
    public void doEffect(ExplosionVNT explosion, Level level, double x, double y, double z, float size) {
        if (level.isClientSide) return;
        level.playSound(null, x, y, z, TINY, SoundSource.BLOCKS, 15.0F, 1.0F);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 1, 0D, 0D, 0D, 0D);
        }
    }
}
