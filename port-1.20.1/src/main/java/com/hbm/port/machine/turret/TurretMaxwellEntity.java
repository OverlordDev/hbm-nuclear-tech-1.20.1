package com.hbm.port.machine.turret;

import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.Guns8Registration;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityTurretMaxwell}: the high-energy MASER turret. It fires no projectile;
 * it heats the current target every tick for ten times its per-tick consumption.
 *
 * <p>Exact values: firing inaccuracy 2, detector grace 5, yaw speed 9, pitch speed 6, elevation 40,
 * depression 35, range {@code 64 + greenLevel * 3}, max power 10,000,000, consumption
 * {@code 10000 - blueLevel * 300} (or 10 with a 5G upgrade), barrel length 2.125, height offset 2,
 * base damage 0.25 and a damage of {@code (blackLevel * 10 + redLevel + 1) * 0.25} against
 * {@code ModDamageSource.microwave}. The nine non-chip slots are scanned for upgrade items every
 * 20 ticks exactly like the original.</p>
 *
 * <p>The port's assembly slice registers the speed/effect/power/overdrive upgrades; the afterburn,
 * 5G and screm upgrades do not exist in the port, so those levels stay at zero and the 5G
 * (astolfization) branch can never be entered. The original beam render flag, the giblet particle
 * packet and the death sound are cosmetic and not ported; microwave damage is mapped to magic
 * damage, which likewise bypasses armor.</p>
 */
public class TurretMaxwellEntity extends TurretEntity {
    public static final long MAX_POWER = 10_000_000L;

    public int beam;
    public double lastDist;

    public int redLevel;
    public int greenLevel;
    public int blueLevel;
    public int blackLevel;
    public int pinkLevel;
    public boolean fiveG;
    public boolean screm;
    public int checkDelay;

    public TurretMaxwellEntity(BlockPos pos, BlockState state) {
        super(TurretRegistration.TURRET_MAXWELL_ENTITY.get(), pos, state);
    }

    @Override public String turretId() { return "turret_maxwell"; }
    /** Original {@code getAmmoList} returns null: the slots hold upgrades, not ammunition. */
    @Override @Nullable public List<BulletConfig> getAmmoList() { return null; }

    @Override public double getAcceptableInaccuracy() { return 2D; }
    @Override public double getDecetorGrace() { return 5D; }
    @Override public double getTurretYawSpeed() { return 9D; }
    @Override public double getTurretPitchSpeed() { return 6D; }
    @Override public double getTurretElevation() { return 40D; }
    @Override public double getTurretDepression() { return 35D; }
    @Override public double getDecetorRange() { return 64D + this.greenLevel * 3; }
    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public long getConsumption() { return this.fiveG ? 10L : 10_000L - this.blueLevel * 300L; }
    @Override public double getBarrelLength() { return 2.125D; }
    @Override public double getHeightOffset() { return 2D; }
    @Override public float getBaseDamage() { return Guns8Registration.TURRET_MAXWELL_DAMAGE; }

    @Override public void tick() {
        if (this.level != null && !this.level.isClientSide) {
            if (this.checkDelay <= 0) {
                this.checkDelay = 20;
                this.scanUpgrades();
            }
            this.checkDelay--;
        }
        super.tick();
    }

    /** Original upgrade scan over slots 1..9. */
    public void scanUpgrades() {
        this.redLevel = 0;
        this.greenLevel = 0;
        this.blueLevel = 0;
        this.blackLevel = 0;
        this.pinkLevel = 0;
        this.fiveG = false;
        this.screm = false;

        for (int slot = SLOT_AMMO_FIRST; slot <= SLOT_AMMO_LAST; slot++) {
            ItemStack stack = this.items.get(slot);
            if (stack.isEmpty()) continue;
            Item item = stack.getItem();
            if (item == AssemblyRegistration.UPGRADE_SPEED_1.get()) this.redLevel += 1;
            if (item == AssemblyRegistration.UPGRADE_SPEED_2.get()) this.redLevel += 2;
            if (item == AssemblyRegistration.UPGRADE_SPEED_3.get()) this.redLevel += 3;
            if (item == AssemblyRegistration.UPGRADE_EFFECT_1.get()) this.greenLevel += 1;
            if (item == AssemblyRegistration.UPGRADE_EFFECT_2.get()) this.greenLevel += 2;
            if (item == AssemblyRegistration.UPGRADE_EFFECT_3.get()) this.greenLevel += 3;
            if (item == AssemblyRegistration.UPGRADE_POWER_1.get()) this.blueLevel += 1;
            if (item == AssemblyRegistration.UPGRADE_POWER_2.get()) this.blueLevel += 2;
            if (item == AssemblyRegistration.UPGRADE_POWER_3.get()) this.blueLevel += 3;
            if (item == AssemblyRegistration.UPGRADE_OVERDRIVE_1.get()) this.blackLevel += 1;
            if (item == AssemblyRegistration.UPGRADE_OVERDRIVE_2.get()) this.blackLevel += 2;
            if (item == AssemblyRegistration.UPGRADE_OVERDRIVE_3.get()) this.blackLevel += 3;
        }
    }

    /** Original {@code updateFiringTick}: ten times the consumption per tick of damage. */
    @Override public void updateFiringTick() {
        long demand = this.getConsumption() * 10L;
        if (this.target == null || this.getPower() < demand) return;

        if (this.fiveG && this.target instanceof Player) {
            // HbmPotion.astolfization is not ported; the original applied it here instead of damage.
        } else {
            this.attackIgnoreIFrame(this.target, this.level.damageSources().magic(),
                    (this.blackLevel * 10 + this.redLevel + 1F) * this.getBaseDamage());
        }

        if (this.pinkLevel > 0) this.target.setSecondsOnFire(this.pinkLevel * 3);

        this.power -= demand;
    }
}
