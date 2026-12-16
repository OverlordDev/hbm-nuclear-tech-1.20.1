package com.hbm.port.machine.turret;

import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.Guns7Registration;
import com.hbm.port.weapon.Guns8Registration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityTurretTauon}: the XVL1456 prototype energy turret.
 *
 * <p>Exact values: detector grace 3, yaw 9, pitch 6, elevation and depression 35, range 128, barrel
 * length {@code 2.0 - 0.0625}, max power 100,000, consumption 1,000 HE/tick, base damage 30 and a
 * five tick firing cycle. Each shot deals {@code 30 * (1 + rand / 3)} - the original rolls a fresh
 * random factor per hit - and consumes one {@code ammo_tau_uranium} item. The original then sent a
 * "tau" particle packet and played {@code weapon.tauShoot}; neither is ported. The original class
 * did not have a GUI ({@code provideGUI} returned {@code GUITurretTauon} while
 * {@code provideContainer} inherited the base container), the port uses the shared turret menu with
 * the original {@code gui_turret_tau.png} texture.</p>
 *
 * <p>{@code BulletConfig.getDamage(null, null, DamageClass.SUBATOMIC)} produced a Sedna damage
 * source without the projectile flag; the port uses {@code damageSources().generic()}, which keeps
 * vanilla armor in the loop like the original did.</p>
 */
public class TurretTauonEntity extends TurretEntity {
    public static final long MAX_POWER = 100_000L;
    public static final long CONSUMPTION = 1_000L;
    public static final int CYCLE = 5;
    /** {@code 2.0D - 0.0625D}. */
    public static final double BARREL = 2.0D - 0.0625D;

    public int timer;
    /** Original render-only beam counter; set to 3 on each shot, decayed client-side. */
    public int beam;
    /** Original client-only rotor spin in degrees. */
    public float spin;
    public float lastSpin;
    /** Original client-side beam length to the synced target position. */
    public double lastDist;

    /** Original client {@code updateEntity}: beam decay, target distance, +45 deg/t spin. */
    @Override public void clientTick() {
        super.clientTick();
        if (this.tPos != null) this.lastDist = this.tPos.distanceTo(this.getTurretPos());
        if (this.beam > 0) this.beam--;
        this.lastSpin = this.spin;
        if (this.tPos != null) this.spin += 45F;
        if (this.spin >= 360F) {
            this.spin -= 360F;
            this.lastSpin -= 360F;
        }
    }

    @Override protected void writeRenderSync(net.minecraft.nbt.CompoundTag tag) { tag.putInt("beam", this.beam); }
    @Override protected void readRenderSync(net.minecraft.nbt.CompoundTag tag) {
        if (tag.contains("beam")) this.beam = tag.getInt("beam");
    }
    @Override protected void afterRenderSync() { this.beam = 0; }

    public TurretTauonEntity(BlockPos pos, BlockState state) {
        this(Turret2Registration.TURRET_TAUON_ENTITY.get(), pos, state);
    }

    public TurretTauonEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type,
            BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override public String turretId() { return "turret_tauon"; }
    /** {@code TileEntityTurretTauon.configs}: only {@code XFactoryAccelerator.tau_uranium}. */
    @Override public List<BulletConfig> getAmmoList() { return List.of(Guns7Registration.TAU_URANIUM); }

    @Override public double getDecetorGrace() { return 3D; }
    @Override public double getTurretYawSpeed() { return 9D; }
    @Override public double getTurretPitchSpeed() { return 6D; }
    @Override public double getTurretElevation() { return 35D; }
    @Override public double getTurretDepression() { return 35D; }
    @Override public double getDecetorRange() { return 128D; }
    @Override public double getBarrelLength() { return BARREL; }
    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public long getConsumption() { return CONSUMPTION; }
    @Override public float getBaseDamage() { return Guns8Registration.TURRET_TAUON_DAMAGE; }

    /** {@code TileEntityTurretTauon.updateFiringTick}: one beam hit every five ticks. */
    @Override
    public void updateFiringTick() {
        this.timer++;
        if (this.timer % CYCLE != 0) return;

        BulletConfig config = this.getFirstConfigLoaded();
        if (config == null || this.target == null) return;

        this.target.hurt(this.level.damageSources().generic(),
                this.getBaseDamage() * (1F + this.level.random.nextFloat() / 3F));
        this.beam = 3;
        this.consumeAmmo(config);
        HbmSounds.play(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                this.worldPosition.getZ(), "weapon.tauShoot", 4.0F,
                0.9F + this.level.random.nextFloat() * 0.3F);
    }
}
