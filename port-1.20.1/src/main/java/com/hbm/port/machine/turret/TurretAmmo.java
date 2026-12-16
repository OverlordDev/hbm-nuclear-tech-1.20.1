package com.hbm.port.machine.turret;

import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.EnumAmmo;
import com.hbm.port.weapon.Guns4Registration;
import com.hbm.port.weapon.Guns8Registration;
import com.hbm.port.weapon.RocketsRegistration;
import java.util.List;

/**
 * Ammunition tables of the ported turrets.
 *
 * <p>The original turrets stored a {@code List<Integer>} of {@code BulletConfig} ids and resolved
 * them through {@code BulletConfig.configs}. The port keeps the same order but stores the configs
 * directly, because the ids are assigned at class-init time in registration order.</p>
 *
 * <p>{@code XFactory50} is not part of any ported weapon slice, so the five .50 BMG rounds the
 * Chekhov loads are declared here with the exact original values: {@code bmg50_sp} is a plain
 * round, {@code bmg50_fmj} has damage 0.8 / threshold negation 7 / armor piercing 0.1,
 * {@code bmg50_jhp} damage 1.5 / headshot 1.5 / armor piercing -0.25, {@code bmg50_ap} penetrates
 * with damage 1.25 / threshold 17.5 / AP 0.15 and {@code bmg50_du} penetrates with damage 1.5 /
 * threshold 21 / AP 0.25. The original casings, smoke and impact lambdas of the .50 BMG family are
 * cosmetic or already absent from the port, so they are not carried over.</p>
 */
public final class TurretAmmo {

    /* ------------------------------------------------------------------ .50 BMG */

    /* The ammo items are constructed inside the item RegisterEvent; the configs are filled there
       through setItem, exactly like the Guns8 ammo_dgk entry. */

    /**
     * The fifth weapon slice declared the five .50 BMG configs as raw configs without an EnumAmmo
     * association because {@code XFactory50} was not ported yet. The tenth weapon slice appends the
     * original {@code EnumAmmo.BMG50_*} constants and binds the canonical configs to them so the
     * Chekhov, gun_amat/gun_m2 and the ammo press all share the same items and configs.
     */
    /** {@code XFactory50.bmg50_sp}: plain round. */
    public static final BulletConfig BMG50_SP = new BulletConfig().setAmmo(EnumAmmo.BMG50_SP);
    /** {@code bmg50_fmj}: damage 0.8, threshold negation 7, armor piercing 0.1. */
    public static final BulletConfig BMG50_FMJ = new BulletConfig().setAmmo(EnumAmmo.BMG50_FMJ)
            .setDamageMult(0.8F).setThresholdNegation(7F).setArmorPiercing(0.1F);
    /** {@code bmg50_jhp}: damage 1.5, headshot 1.5, armor piercing -0.25. */
    public static final BulletConfig BMG50_JHP = new BulletConfig().setAmmo(EnumAmmo.BMG50_JHP)
            .setDamageMult(1.5F).setHeadshot(1.5F).setArmorPiercing(-0.25F);
    /** {@code bmg50_ap}: penetrates, no falloff by pen, damage 1.25, threshold 17.5, AP 0.15. */
    public static final BulletConfig BMG50_AP = new BulletConfig().setAmmo(EnumAmmo.BMG50_AP)
            .setDoesPenetrate(true).setDamageFalloffByPen(false).setDamageMult(1.25F)
            .setThresholdNegation(17.5F).setArmorPiercing(0.15F);
    /** {@code bmg50_du}: penetrates, no falloff by pen, damage 1.5, threshold 21, AP 0.25. */
    public static final BulletConfig BMG50_DU = new BulletConfig().setAmmo(EnumAmmo.BMG50_DU)
            .setDoesPenetrate(true).setDamageFalloffByPen(false).setDamageMult(1.5F)
            .setThresholdNegation(21F).setArmorPiercing(0.25F);

    /** {@code TileEntityTurretChekhov.configs}, in the original order. */
    public static final List<BulletConfig> CHEKHOV = List.of(BMG50_SP, BMG50_FMJ, BMG50_JHP,
            BMG50_AP, BMG50_DU);

    /** {@code TileEntityTurretFriendly.configs}: the four 5.56mm rounds of {@code XFactory556mm}. */
    public static final List<BulletConfig> FRIENDLY = List.of(Guns4Registration.R556_SP,
            Guns4Registration.R556_FMJ, Guns4Registration.R556_JHP, Guns4Registration.R556_AP);

    /** {@code TileEntityTurretJeremy.configs}: the five 240mm shells of {@code XFactoryTurret}. */
    public static final List<BulletConfig> JEREMY = List.of(Guns8Registration.SHELL_STOCK,
            Guns8Registration.SHELL_EXPLOSIVE, Guns8Registration.SHELL_APFSDS_T,
            Guns8Registration.SHELL_APFSDS_DU, Guns8Registration.SHELL_W9);

    /** {@code TileEntityTurretRichard.configs}: every {@code XFactoryRocket.rocket_ml} round. */
    public static final List<BulletConfig> RICHARD = List.of(RocketsRegistration.ROCKET_ML);

    /** {@code TileEntityTurretHoward.configs}: the single Goalkeeper belt round. */
    public static final List<BulletConfig> HOWARD = List.of(Guns8Registration.DGK_NORMAL);

    private TurretAmmo() { }
}
