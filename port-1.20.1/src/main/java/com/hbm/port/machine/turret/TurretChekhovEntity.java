package com.hbm.port.machine.turret;

import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.CasingEjector;
import com.hbm.port.weapon.Guns8Registration;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code TileEntityTurretChekhov}: the .50 BMG heavy machine gun.
 *
 * <p>Exact values: elevation 45, max power 10,000, barrel length 3.5, firing inaccuracy 15, a two
 * tick cycle after the original 20 tick spin-up ({@code timer > 20 && timer % 2 == 0}) and base
 * damage 10. It consumes one .50 BMG round per shot, plays the Chekhov fire sound and ejects the
 * original BMG50 casing; the muzzle "largeexplode" particle packet is not ported.</p>
 */
public class TurretChekhovEntity extends TurretEntity {
    public static final long MAX_POWER = 10_000L;

    /** Original {@code timer}; counts firing ticks and cools down without a target. */
    public int timer;
    /** Original client-only barrel spin in degrees ({@code spin}/{@code lastSpin}). */
    public float spin;
    public float lastSpin;
    private float accel;
    private boolean manual;

    /** Original {@code manualSetup()}: one manual spin-up pulse from the GUI button. */
    public void manualSetup() { this.manual = true; }

    /** Original client {@code updateEntity}: accel toward 45 deg/t while a target is held. */
    @Override public void clientTick() {
        super.clientTick();
        if (this.tPos != null || this.manual) this.accel = Math.min(45F, this.accel += 2F);
        else this.accel = Math.max(0F, this.accel -= 2F);
        this.manual = false;
        this.lastSpin = this.spin;
        this.spin += this.accel;
        if (this.spin >= 360F) {
            this.spin -= 360F;
            this.lastSpin -= 360F;
        }
    }

    public TurretChekhovEntity(BlockPos pos, BlockState state) {
        this(TurretRegistration.TURRET_CHEKHOV_ENTITY.get(), pos, state);
    }

    protected TurretChekhovEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type,
            BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override public String turretId() { return "turret_chekhov"; }
    @Override @Nullable public List<BulletConfig> getAmmoList() { return TurretAmmo.CHEKHOV; }

    @Override public double getTurretElevation() { return 45D; }
    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public double getBarrelLength() { return 3.5D; }
    @Override public double getAcceptableInaccuracy() { return 15D; }
    @Override public float getBaseDamage() { return Guns8Registration.TURRET_CHEKHOV_DAMAGE; }

    /** Original {@code getDelay}. */
    public int getDelay() { return 2; }

    protected static final CasingEjector CASING_EJECTOR = new CasingEjector()
            .setMotion(-0.8D, 0.8D, 0D).setAngleRange(0.1F, 0.1F);

    @Override public boolean usesCasings() { return true; }
    @Override protected CasingEjector getEjector() { return CASING_EJECTOR; }

    @Override protected Vec3 getCasingSpawnPos() {
        Vec3 pos = this.getTurretPos();
        Vec3 vec = new Vec3(-1.125D, 0.125D, 0.25D)
                .zRot((float) -this.rotationPitch)
                .yRot((float) -(this.rotationYaw + Math.PI * 0.5D));
        return pos.add(vec);
    }

    @Override public void tick() {
        super.tick();
        if (this.level != null && !this.level.isClientSide && this.tPos == null) {
            this.timer--;
            if (this.timer > 20) this.timer = 20;
            if (this.timer < 0) this.timer = 0;
        }
    }

    /** Original {@code updateFiringTick}: spin-up, then one round every {@link #getDelay} ticks. */
    @Override public void updateFiringTick() {
        this.timer++;
        if (this.timer > 20 && this.timer % this.getDelay() == 0) {
            BulletConfig config = this.getFirstConfigLoaded();
            if (config != null) {
                this.cachedCasingConfig = config.casing;
                this.spawnBullet(config);
                this.consumeAmmo(config);
                HbmSounds.play(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                        this.worldPosition.getZ(), "turret.chekhov_fire", 2.0F, 1.0F);
            }
        }
    }
}
