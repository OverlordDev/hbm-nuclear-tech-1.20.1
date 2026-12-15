package com.hbm.port.explosion;

import net.minecraft.world.level.Level;

/** {@code com.hbm.explosion.vanillant.interfaces.IExplosionSFX}. */
public interface IExplosionSFX {
    void doEffect(ExplosionVNT explosion, Level level, double x, double y, double z, float size);
}
