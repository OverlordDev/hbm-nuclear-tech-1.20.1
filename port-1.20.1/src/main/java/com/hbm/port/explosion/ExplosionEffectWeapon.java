package com.hbm.port.explosion;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * {@code ExplosionEffectWeapon}: the original composed a client-side small-explosion cloud from
 * these three parameters and played no sound. The parameters are kept verbatim; server-side only
 * the vanilla emitter particle is sent (the client cloud creator is not ported).
 */
public class ExplosionEffectWeapon implements IExplosionSFX {
    public final int cloudCount;
    public final float cloudScale;
    public final float cloudSpeedMult;

    public ExplosionEffectWeapon(int cloudCount, float cloudScale, float cloudSpeedMult) {
        this.cloudCount = cloudCount;
        this.cloudScale = cloudScale;
        this.cloudSpeedMult = cloudSpeedMult;
    }

    @Override
    public void doEffect(ExplosionVNT explosion, Level level, double x, double y, double z, float size) {
        if (level.isClientSide) return;
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 1, 0D, 0D, 0D, 0D);
        }
    }
}
