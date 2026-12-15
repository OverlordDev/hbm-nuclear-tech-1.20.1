package com.hbm.port.explosion;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/**
 * {@code ExplosionEffectAmat}: below size 15 the standard explode sound at 0.7 pitch, otherwise
 * the muke explosion at volume 15, pitch 1. The {@code AuxParticlePacketNT} cloud is client-side
 * and not ported; one emitter particle stands in.
 */
public class ExplosionEffectAmat implements IExplosionSFX {
    private static final SoundEvent MUKE = SoundEvent.createVariableRangeEvent(
            new ResourceLocation("hbm:weapon.mukeexplosion"));

    @Override
    public void doEffect(ExplosionVNT explosion, Level level, double x, double y, double z, float size) {
        if (size < 15) {
            float pitch = (1.4F + (level.random.nextFloat() - level.random.nextFloat()) * 0.2F) * 0.7F;
            level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 4.0F, pitch);
        } else {
            level.playSound(null, x, y, z, MUKE, SoundSource.BLOCKS, 15.0F, 1.0F);
        }
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 1, 0D, 0D, 0D, 0D);
        }
    }
}
