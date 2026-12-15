package com.hbm.port.explosion;

import net.minecraft.world.entity.Entity;

/** {@code com.hbm.explosion.vanillant.interfaces.ICustomDamageHandler}. */
public interface ICustomDamageHandler {
    void handleAttack(ExplosionVNT explosion, Entity entity, double distanceScaled);
}
