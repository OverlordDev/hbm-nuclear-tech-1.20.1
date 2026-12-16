package com.hbm.port.machine.turret;

import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.CasingEjector;
import com.hbm.port.weapon.Guns8Registration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code TileEntityTurretSentry}: "Brown", the 9mm sentry turret.
 *
 * <p>Exact values: depression 20, elevation 20, detector interval 10, range 24, grace 2, max power
 * 1,000, consumption 5 HE/tick, barrel length 1.25, firing inaccuracy 15, no thermal vision and base
 * damage 5. It fires one round every ten ticks from the four {@code XFactory9mm} rounds
 * ({@code p9_sp/fmj/jhp/ap}) and consumes one item per shot. The casing eject uses the original
 * sentry ejector payload; the alternating muzzle flash particles are not ported, so the port
 * fires straight from the pivot without the side offset.</p>
 */
public class TurretSentryEntity extends TurretEntity {
    public static final long MAX_POWER = 1_000L;
    public static final long CONSUMPTION = 5L;
    public static final double BARREL = 1.25D;
    public static final int CYCLE = 10;

    public int timer;
    /** Original {@code shotSide}: alternates the firing barrel (and its recoil pulse). */
    public boolean shotSide;
    /** Original client-only barrel recoil positions in blocks. */
    public double barrelLeftPos;
    public double barrelRightPos;
    public double lastBarrelLeftPos;
    public double lastBarrelRightPos;
    public boolean retractingLeft;
    public boolean retractingRight;
    /** Server one-shot pulses, synced then cleared like the original {@code serialize}. */
    public boolean didJustShootLeft;
    public boolean didJustShootRight;

    /** Original client {@code updateEntity}: recoil pins at 0.5/t retract, 0.25/t push. */
    @Override public void clientTick() {
        super.clientTick();
        this.lastBarrelLeftPos = this.barrelLeftPos;
        this.lastBarrelRightPos = this.barrelRightPos;
        if (this.retractingLeft) {
            this.barrelLeftPos += 0.5F;
            if (this.barrelLeftPos >= 1) this.retractingLeft = false;
        } else {
            this.barrelLeftPos -= 0.25F;
            if (this.barrelLeftPos < 0) this.barrelLeftPos = 0;
        }
        if (this.retractingRight) {
            this.barrelRightPos += 0.5F;
            if (this.barrelRightPos >= 1) this.retractingRight = false;
        } else {
            this.barrelRightPos -= 0.25F;
            if (this.barrelRightPos < 0) this.barrelRightPos = 0;
        }
    }

    @Override protected void writeRenderSync(net.minecraft.nbt.CompoundTag tag) {
        tag.putBoolean("didJustShootLeft", this.didJustShootLeft);
        tag.putBoolean("didJustShootRight", this.didJustShootRight);
    }
    @Override protected void readRenderSync(net.minecraft.nbt.CompoundTag tag) {
        if (tag.contains("didJustShootLeft")) this.retractingLeft = tag.getBoolean("didJustShootLeft");
        if (tag.contains("didJustShootRight")) this.retractingRight = tag.getBoolean("didJustShootRight");
    }
    @Override protected void afterRenderSync() {
        this.didJustShootLeft = false;
        this.didJustShootRight = false;
    }

    public TurretSentryEntity(BlockPos pos, BlockState state) {
        this(Turret2Registration.TURRET_SENTRY_ENTITY.get(), pos, state);
    }

    public TurretSentryEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type,
            BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override public String turretId() { return "turret_sentry"; }
    @Override public List<BulletConfig> getAmmoList() { return Turret2Ammo.SENTRY; }

    @Override public double getTurretDepression() { return 20D; }
    @Override public double getTurretElevation() { return 20D; }
    @Override public int getDecetorInterval() { return 10; }
    @Override public double getDecetorRange() { return 24D; }
    @Override public double getDecetorGrace() { return 2D; }
    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public long getConsumption() { return CONSUMPTION; }
    @Override public double getBarrelLength() { return BARREL; }
    @Override public double getAcceptableInaccuracy() { return 15D; }
    @Override public boolean hasThermalVision() { return false; }
    @Override public float getBaseDamage() { return Guns8Registration.TURRET_BROWN_DAMAGE; }

    /** Original lock-on beep when a fresh target is acquired. */
    @Override public void seekNewTarget() {
        Object previous = this.target;
        super.seekNewTarget();
        if (previous != this.target && this.target != null && this.level != null && !this.level.isClientSide) {
            HbmSounds.play(this.level, this.target.getX(), this.target.getY(), this.target.getZ(),
                    "turret.sentry_lockon", 2.0F, 1.5F);
        }
    }

    /** {@code TileEntityTurretSentry.updateFiringTick}: one 9mm round every ten ticks. */
    @Override
    public void updateFiringTick() {
        this.timer++;
        if (this.timer % CYCLE != 0) return;

        BulletConfig config = this.getFirstConfigLoaded();
        if (config == null) return;
        this.cachedCasingConfig = config.casing;
        this.spawnBullet(config);
        this.consumeAmmo(config);
        HbmSounds.play(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                this.worldPosition.getZ(), "turret.sentry_fire", 2.0F, 1.0F);
        if (this.shotSide) this.didJustShootLeft = true;
        else this.didJustShootRight = true;
        this.shotSide = !this.shotSide;
    }

    private static final CasingEjector SENTRY_EJECTOR = new CasingEjector()
            .setMotion(-0.3D, 0.6D, 0D).setAngleRange(0.01F, 0.01F);

    @Override protected CasingEjector getEjector() {
        return SENTRY_EJECTOR.setMotion(0.2D, 0.2D, 0D);
    }

    @Override public boolean usesCasings() { return true; }

    @Override protected Vec3 getCasingSpawnPos() {
        Vec3 pos = this.getTurretPos();
        Vec3 vec = new Vec3(0D, 0.25D, -0.125D)
                .zRot((float) -this.rotationPitch)
                .yRot((float) -(this.rotationYaw + Math.PI * 0.5D));
        return pos.add(vec);
    }
}
