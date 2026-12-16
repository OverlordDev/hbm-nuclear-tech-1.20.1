package com.hbm.port.machine.turret;

import com.hbm.port.config.HbmConfig;

import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.Guns8Registration;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityTurretHowardDamaged}: the wrecked "Methusalem" CIWS.
 *
 * <p>Exact values: no power requirement and always on, yaw speed 3, pitch speed 2, range 16,
 * detector grace 5, no thermal vision, base damage 2, a four tick cycle with half the CIWS hit
 * chance (25 percent) and a target filter that accepts every living entity except creative
 * players, ignoring the four target flags. It has no GUI and no ammo in the original, and it drops
 * nothing when broken.</p>
 */
public class TurretHowardDamagedEntity extends TurretHowardEntity {

    public TurretHowardDamagedEntity(BlockPos pos, BlockState state) {
        super(TurretRegistration.TURRET_HOWARD_DAMAGED_ENTITY.get(), pos, state);
    }

    @Override public String turretId() { return "turret_howard_damaged"; }
    @Override public boolean hasPower() { return true; }
    @Override public boolean isOn() { return true; }
    @Override public double getTurretYawSpeed() { return 3D; }
    @Override public double getTurretPitchSpeed() { return 2D; }
    @Override public double getDecetorRange() { return 16D; }
    @Override public double getDecetorGrace() { return 5D; }
    @Override public boolean hasThermalVision() { return false; }
    @Override public float getBaseDamage() { return Guns8Registration.TURRET_METHUSALEM_DAMAGE; }

    /** Original {@code entityAcceptableTarget}: any living entity, creative players excepted. */
    @Override public boolean entityAcceptableTarget(Entity e) {
        if (e instanceof Player player && player.getAbilities().instabuild) return false;
        return e instanceof LivingEntity;
    }

    /** Original {@code updateFiringTick}: one hit roll every four ticks, no ammo, half hitrate. */
    @Override public void updateFiringTick() {
        this.timer++;
        if (this.tPos == null || this.timer % 4 != 0) return;

        HbmSounds.play(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                this.worldPosition.getZ(), "turret.howard_fire", 4.0F,
                0.7F + this.level.random.nextFloat() * 0.3F);
        this.cachedCasingConfig = TurretAmmo.CASING_DGK;
        this.spawnCasing();
        if (this.level.random.nextInt(100) + 1 <= HbmConfig.ciwsAccuracy() * 0.5 && this.target != null) {
            this.attackIgnoreIFrame(this.target, this.level.damageSources().generic(),
                    this.getBaseDamage() + this.level.random.nextInt(2));
        }
    }
}
