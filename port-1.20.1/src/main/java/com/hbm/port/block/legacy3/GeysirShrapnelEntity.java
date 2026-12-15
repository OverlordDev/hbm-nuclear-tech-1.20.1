package com.hbm.port.block.legacy3;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Port of the default-state {@code EntityShrapnel} fired by the nether geyser: 15 damage on entity
 * hit, then after five ticks impact lava particles and {@code random.fizz}. The original custom
 * shrapnel damage source is not ported, so generic damage is used.
 */
public class GeysirShrapnelEntity extends ThrowableProjectile {
    public GeysirShrapnelEntity(EntityType<? extends GeysirShrapnelEntity> type, Level level) {
        super(type, level);
        this.setSecondsOnFire(0);
    }

    public GeysirShrapnelEntity(Level level, double x, double y, double z) {
        this(Legacy3Registration.SHRAPNEL_ENTITY.get(), level);
        this.setPos(x, y, z);
    }

    @Override protected void defineSynchedData() { }

    @Override
    protected void onHit(HitResult hit) {
        if (!(this.level() instanceof ServerLevel server)) return;
        if (hit instanceof EntityHitResult target) target.getEntity().hurt(this.damageSources().generic(), 15F);
        if (this.tickCount > 5) {
            server.sendParticles(ParticleTypes.LAVA, this.getX(), this.getY(), this.getZ(), 5, 0D, 0D, 0D, 0D);
            server.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.FIRE_EXTINGUISH,
                    SoundSource.BLOCKS, 1F, 1F);
            this.discard();
        }
    }
}
