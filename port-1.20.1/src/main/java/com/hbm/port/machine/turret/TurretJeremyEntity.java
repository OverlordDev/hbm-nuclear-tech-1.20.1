package com.hbm.port.machine.turret;

import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.Guns8Registration;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code TileEntityTurretJeremy}: the 240mm autocannon.
 *
 * <p>Exact values: detector grace 16, depression 45, max power 10,000, barrel length 4.25, range 80
 * and a 40 tick cycle with no spin-up. One shell is consumed per shot; the reloading sound and the
 * deferred composeEffect casing (22 tick delay) are ported.</p>
 */
public class TurretJeremyEntity extends TurretEntity {
    public static final long MAX_POWER = 10_000L;
    public static final int CYCLE = 40;

    public int timer;
    /** Original {@code reload}: only drives the reload sound, kept for parity. */
    public int reload;

    public TurretJeremyEntity(BlockPos pos, BlockState state) {
        super(TurretRegistration.TURRET_JEREMY_ENTITY.get(), pos, state);
    }

    @Override public String turretId() { return "turret_jeremy"; }
    @Override @Nullable public List<BulletConfig> getAmmoList() { return TurretAmmo.JEREMY; }

    @Override public double getDecetorGrace() { return 16D; }
    @Override public double getTurretDepression() { return 45D; }
    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public double getBarrelLength() { return 4.25D; }
    @Override public double getDecetorRange() { return 80D; }
    @Override public float getBaseDamage() { return Guns8Registration.TURRET_JEREMY_DAMAGE; }

    @Override public void tick() {
        if (this.reload > 0 && this.level != null && !this.level.isClientSide) {
            this.reload--;
            if (this.reload == 1) {
                HbmSounds.play(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                        this.worldPosition.getZ(), "turret.jeremy_reload", 2.0F, 1.0F);
            }
        }
        super.tick();
    }

    /** Original {@code updateFiringTick}: one shell every 40 ticks and a 20 tick reload timer. */
    @Override public void updateFiringTick() {
        this.timer++;
        if (this.timer % CYCLE == 0) {
            BulletConfig config = this.getFirstConfigLoaded();
            if (config != null) {
                this.cachedCasingConfig = config.casing;
                this.spawnBullet(config);
                this.consumeAmmo(config);
                HbmSounds.play(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                        this.worldPosition.getZ(), "turret.jeremy_fire", 4.0F, 1.0F);
                this.reload = 20;
            }
        }
    }

    @Override public boolean usesCasings() { return true; }
    @Override public int casingDelay() { return 22; }

    @Override protected Vec3 getCasingSpawnPos() {
        Vec3 pos = this.getTurretPos();
        Vec3 vec = new Vec3(-2D, 0D, 0D)
                .zRot((float) -this.rotationPitch)
                .yRot((float) -(this.rotationYaw + Math.PI * 0.5D));
        return pos.add(vec);
    }

    @Override protected void spawnCasing() {
        if (this.cachedCasingConfig == null || this.level == null) return;
        Vec3 spawn = this.getCasingSpawnPos();
        float yaw = (float) Math.toDegrees(this.rotationYaw);
        float pitch = (float) -Math.toDegrees(this.rotationPitch);
        TurretCasings.composeEffect(this.level, spawn.x, spawn.y, spawn.z, yaw, pitch,
                -0.2D, -0.2D, 0D, 0.01D, -5F, 0F, this.cachedCasingConfig.getName(), true, 100,
                0.5D, 20);
        this.cachedCasingConfig = null;
    }
}
