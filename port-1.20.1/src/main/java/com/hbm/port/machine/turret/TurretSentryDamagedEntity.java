package com.hbm.port.machine.turret;

import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.Guns8Registration;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityTurretSentryDamaged}: "Edwin", the wrecked sentry.
 *
 * <p>Exact values: no power requirement and always on, yaw 3, pitch 2, no thermal vision, base
 * damage 5 and the fixed {@code XFactory9mm.p9_fmj} round. The target filter accepts every living
 * entity except creative players, ignoring the four target flags. The original alternated between
 * spawning the bullet and only playing the ejection sound on the other half of its ten tick cycle,
 * so the effective rate is one round per twenty ticks; the port keeps that alternation (the
 * cosmetic half ejects the original p9_fmj casing without firing) and consumes no ammunition,
 * like the original.</p>
 */
public class TurretSentryDamagedEntity extends TurretSentryEntity {

    /** Original {@code shotSide}, which starts false so the first cycle is the cosmetic half. */
    public boolean shotSide;

    public TurretSentryDamagedEntity(BlockPos pos, BlockState state) {
        super(Turret2Registration.TURRET_SENTRY_DAMAGED_ENTITY.get(), pos, state);
    }

    public TurretSentryDamagedEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type,
            BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override public String turretId() { return "turret_sentry_damaged"; }
    @Override public boolean hasPower() { return true; }
    @Override public boolean isOn() { return true; }
    @Override public double getTurretYawSpeed() { return 3D; }
    @Override public double getTurretPitchSpeed() { return 2D; }
    @Override public boolean hasThermalVision() { return false; }
    @Override public float getBaseDamage() { return Guns8Registration.TURRET_EDWIN_DAMAGE; }

    /** Original {@code entityAcceptableTarget}: any living entity, creative players excepted. */
    @Override public boolean entityAcceptableTarget(Entity e) {
        if (e instanceof Player player && player.getAbilities().instabuild) return false;
        return e instanceof LivingEntity;
    }

    /** Original {@code updateFiringTick}: a bullet on every second ten tick cycle. */
    @Override public void updateFiringTick() {
        this.timer++;
        if (this.timer % CYCLE != 0) return;

        BulletConfig config = Turret2Ammo.SENTRY_DAMAGED;
        if (config != null) {
            this.cachedCasingConfig = config.casing;
            HbmSounds.play(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                    this.worldPosition.getZ(), "turret.sentry_fire", 2.0F, this.shotSide ? 1.0F : 0.75F);
            if (this.shotSide) {
                this.spawnBullet(config);
            } else if (this.usesCasings()) {
                if (this.casingDelay() == 0) this.spawnCasing();
                else this.casingDelay = this.casingDelay();
            }
        }
        if (this.shotSide) this.didJustShootLeft = true;
        else this.didJustShootRight = true;
        this.shotSide = !this.shotSide;
    }
}
