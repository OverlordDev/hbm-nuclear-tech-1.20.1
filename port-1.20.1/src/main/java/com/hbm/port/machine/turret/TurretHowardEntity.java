package com.hbm.port.machine.turret;

import com.hbm.port.config.HbmConfig;

import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.CasingEjector;
import com.hbm.port.weapon.Guns8Registration;
import com.hbm.port.weapon.SpentCasing;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code TileEntityTurretHoward} on top of {@code TileEntityTurretRadarCommandBase}: the
 * Goalkeeper twin chaingun CIWS.
 *
 * <p>Exact values: height offset 2.25, detector grace 3, yaw speed 12, pitch speed 8, elevation 90,
 * depression 50, range 250, barrel length 3.25, max power 50,000, consumption 500 HE/tick, base
 * damage 2 and the 50 percent {@code ciwsHitrate}. A 100 count burst is loaded from one
 * {@code ammo_dgk} item, the burst fires in pairs of ticks and every second tick rolls the hit
 * chance against the current target for {@code damage + rand(2)}. Howard fired no projectile, so
 * neither does the port; the original shrapnel damage type is mapped to generic damage.</p>
 *
 * <p>Howard receives radar-designated targets through {@link TurretRadarCommandEntity}, ejects
 * two DGK casings per firing tick with the original ejector payload and plays the original
 * reload/fire sounds.</p>
 */
public class TurretHowardEntity extends TurretRadarCommandEntity {
    public static final long MAX_POWER = 50_000L;
    public static final long CONSUMPTION = 500L;
    public static final int BURST = 100;

    public int loaded;
    public int timer;
    /** Original client-only barrel spin in degrees, shared with the damaged Howard. */
    public float spin;
    public float lastSpin;

    /** Original client {@code updateEntity}: +45 deg/t while a target position is synced. */
    @Override public void clientTick() {
        super.clientTick();
        this.lastSpin = this.spin;
        if (this.tPos != null) this.spin += 45F;
        if (this.spin >= 360F) {
            this.spin -= 360F;
            this.lastSpin -= 360F;
        }
    }

    public TurretHowardEntity(BlockPos pos, BlockState state) {
        this(TurretRegistration.TURRET_HOWARD_ENTITY.get(), pos, state);
    }

    protected TurretHowardEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type,
            BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override public String turretId() { return "turret_howard"; }
    @Override @Nullable public List<BulletConfig> getAmmoList() { return TurretAmmo.HOWARD; }

    @Override public double getHeightOffset() { return 2.25D; }
    @Override public double getDecetorGrace() { return 3D; }
    @Override public double getTurretYawSpeed() { return 12D; }
    @Override public double getTurretPitchSpeed() { return 8D; }
    @Override public double getTurretElevation() { return 90D; }
    @Override public double getTurretDepression() { return 50D; }
    @Override public double getDecetorRange() { return 250D; }
    @Override public double getBarrelLength() { return 3.25D; }
    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public long getConsumption() { return CONSUMPTION; }
    @Override public float getBaseDamage() { return Guns8Registration.TURRET_HOWARD_DAMAGE; }

    @Override public void tick() {
        if (this.level != null && !this.level.isClientSide && this.loaded <= 0) {
            BulletConfig config = this.getFirstConfigLoaded();
            if (config != null) {
                this.consumeAmmo(config);
                HbmSounds.play(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                        this.worldPosition.getZ(), "turret.howard_reload", 4.0F, 1.0F);
                this.loaded = BURST;
            }
        }
        super.tick();
    }

    /** Original {@code updateFiringTick}: casing pair and burst damage, one hit roll every second tick. */
    @Override public void updateFiringTick() {
        this.timer++;
        if (this.loaded <= 0 || this.tPos == null) return;

        SpentCasing casing = TurretAmmo.CASING_DGK;
        HbmSounds.play(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                this.worldPosition.getZ(), "turret.howard_fire", 4.0F,
                0.9F + this.level.random.nextFloat() * 0.3F);
        HbmSounds.play(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                this.worldPosition.getZ(), "turret.howard_fire", 4.0F,
                1.0F + this.level.random.nextFloat() * 0.3F);
        for (int i = 0; i < 2; i++) {
            this.cachedCasingConfig = casing;
            this.spawnCasing();
        }

        if (this.timer % 2 == 0) {
            this.loaded--;
            if (this.level.random.nextInt(100) + 1 <= HbmConfig.ciwsAccuracy() && this.target != null) {
                this.attackIgnoreIFrame(this.target, this.level.damageSources().generic(),
                        this.getBaseDamage() + this.level.random.nextInt(2));
            }
        }
    }

    @Override protected Vec3 getCasingSpawnPos() {
        Vec3 pos = this.getTurretPos();
        Vec3 vec = new Vec3(-0.875D, 0.2D, -0.125D)
                .zRot((float) -this.rotationPitch)
                .yRot((float) -(this.rotationYaw + Math.PI * 0.5D));
        return pos.add(vec);
    }

    private static final CasingEjector HOWARD_EJECTOR = new CasingEjector()
            .setAngleRange(0.01F, 0.01F).setMotion(0D, 0D, -0.1D);

    @Override protected CasingEjector getEjector() {
        return HOWARD_EJECTOR.setMotion(0.4D, 0D, 0D).setAngleRange(0.02F, 0.03F);
    }

    @Override public boolean usesCasings() { return true; }

    @Override protected void loadTurret(CompoundTag tag) { this.loaded = tag.getInt("loaded"); }
    @Override protected void saveTurret(CompoundTag tag) { tag.putInt("loaded", this.loaded); }
}
