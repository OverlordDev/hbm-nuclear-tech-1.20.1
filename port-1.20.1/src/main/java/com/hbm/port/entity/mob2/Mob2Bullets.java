package com.hbm.port.entity.mob2;

import com.hbm.port.weapon.BulletConfig;

/** Projectile configs used by the mobs2 NPC attacks (appended to the port's registry on first use). */
final class Mob2Bullets {
    /** Chopper gun: speed 3, low damage rolled by the chopper (3 + rand(5)). */
    static final BulletConfig CHOPPER = new BulletConfig().setAmmoId("coin_maskman")
            .setGrav(0.0D).setLife(45).setSpread(0F);
    /** UFO homing rocket fallback: damage 50 on hit, gravity 0.1, life 100. */
    static final BulletConfig UFO_ROCKET = new BulletConfig().setAmmoId("coin_maskman")
            .setDamage(50F, 50F).setGrav(0.1D).setLife(100).setSpread(0F);

    private Mob2Bullets() { }
}
