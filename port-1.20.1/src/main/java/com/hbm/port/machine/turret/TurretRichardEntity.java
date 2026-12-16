package com.hbm.port.machine.turret;

import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.Guns8Registration;
import com.hbm.port.weapon.RocketEntity;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code TileEntityTurretRichard}: the rocket launcher turret.
 *
 * <p>Exact values: 25 degree depression and elevation, barrel length 1.25, max power 10,000,
 * detector grace 8, range 64, a 100 tick reload that loads 17 rockets and a 10 tick launch cycle.
 * The original spawned the MK4 projectile and set {@code lockonTarget} to the turret's current
 * target, so the port spawns the ported {@link RocketEntity} with that lock-on target instead of a
 * plain bullet; the rocket configs themselves are the unmodified {@code XFactoryRocket.rocket_ml}
 * rounds.</p>
 */
public class TurretRichardEntity extends TurretEntity {
    public static final long MAX_POWER = 10_000L;
    public static final int RELOAD = 100;
    public static final int MAGAZINE = 17;
    public static final int CYCLE = 10;

    public int timer;
    /** Rockets currently in the launcher, synced in the original for its GUI lamp. */
    public int loaded;
    public int reloadTimer;

    public TurretRichardEntity(BlockPos pos, BlockState state) {
        super(TurretRegistration.TURRET_RICHARD_ENTITY.get(), pos, state);
    }

    @Override public String turretId() { return "turret_richard"; }
    @Override @Nullable public List<BulletConfig> getAmmoList() { return TurretAmmo.RICHARD; }

    @Override public double getTurretDepression() { return 25D; }
    @Override public double getTurretElevation() { return 25D; }
    @Override public double getBarrelLength() { return 1.25D; }
    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public double getDecetorGrace() { return 8D; }
    @Override public double getDecetorRange() { return 64D; }
    @Override public float getBaseDamage() { return Guns8Registration.TURRET_RICHARD_DAMAGE; }

    @Override public void tick() {
        super.tick();
        if (this.level == null || this.level.isClientSide) return;

        if (this.reloadTimer > 0) {
            this.reloadTimer--;
            if (this.reloadTimer == 0) this.loaded = MAGAZINE;
        }
        if (this.loaded <= 0 && this.reloadTimer <= 0 && this.getFirstConfigLoaded() != null) {
            this.reloadTimer = RELOAD;
        }
        if (this.getFirstConfigLoaded() == null) this.loaded = 0;
    }

    /** Original {@code updateFiringTick}: launches while loaded, one rocket per 10 ticks. */
    @Override public void updateFiringTick() {
        if (this.reloadTimer > 0) return;
        this.timer++;
        if (this.timer % CYCLE == 0) {
            BulletConfig config = this.getFirstConfigLoaded();
            if (config != null) {
                this.spawnBullet(config);
                this.consumeAmmo(config);
                HbmSounds.play(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                        this.worldPosition.getZ(), "turret.richard_fire", 2.0F, 1.0F);
                this.loaded--;
            } else {
                this.loaded = 0;
            }
        }
    }

    /** Original {@code spawnBullet} override with {@code proj.lockonTarget = this.target}. */
    @Override public void spawnBullet(BulletConfig bullet) {
        Vec3 pos = this.getTurretPos();
        Vec3 vec = new Vec3(this.getBarrelLength(), 0, 0)
                .zRot((float) -this.rotationPitch)
                .yRot((float) -(this.rotationYaw + Math.PI * 0.5));
        RocketEntity rocket = new RocketEntity(this.level, bullet,
                this.getBaseDamage() * bullet.damageMult, bullet.spread,
                (float) this.rotationYaw, (float) this.rotationPitch, this.target);
        rocket.setPos(pos.x + vec.x, pos.y + vec.y, pos.z + vec.z);
        this.level.addFreshEntity(rocket);
    }

    @Override protected void loadTurret(CompoundTag tag) { this.loaded = tag.getInt("loaded"); }
    @Override protected void saveTurret(CompoundTag tag) { tag.putInt("loaded", this.loaded); }
}
