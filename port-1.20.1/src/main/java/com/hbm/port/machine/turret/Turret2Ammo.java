package com.hbm.port.machine.turret;

import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.Guns3Registration;
import com.hbm.port.weapon.SpentCasing;
import com.hbm.port.weapon.SpentCasing.CasingType;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.item.Item;

/**
 * Ammunition tables of the second turret slice: the twelve 16" artillery shells of
 * {@code ItemAmmoArty}, the eight 227mm/610mm rocket pods of {@code ItemAmmoHIMARS} and the four
 * 9mm rounds the sentry loads.
 *
 * <p>Like {@link TurretAmmo}, the original {@code List<Integer>} of {@code BulletConfig} ids is
 * replaced by direct config references, because the ids depend on class-init order. The artillery
 * shells are not {@code BulletConfig}s in the original either - they are an {@code ArtilleryShell}
 * table indexed by the item damage value - so they keep that shape here: {@link Shell} carries the
 * exact {@code standardExplosion} arguments ({@code size}, {@code rangeMod}, {@code breaksBlocks})
 * and the cluster parameters, {@link Pod} carries the original {@code amount} (six rockets for a
 * sixfold pod, one for a single pod).</p>
 *
 * <p>The items are one registry entry per variant (the port convention, see
 * {@code Guns8Registration}), named after the original unlocalized names, so
 * {@code item.getItemDamage()} becomes the array index that the original used.</p>
 */
public final class Turret2Ammo {

    /** {@code ItemAmmoArty.ArtilleryShell.onImpact} variants, one per original anonymous class. */
    public enum Impact {
        /** {@code standardExplosion(shell, mop, size, rangeMod, breaksBlocks)}. */
        STANDARD,
        /** The standard explosion plus shrapnel, ignition and the phosphorus potion effect. */
        PHOSPHORUS,
        /** {@code ExplosionNukeSmall.explode(..., PARAMS_MEDIUM)}. */
        MINI_NUKE,
        /** {@code EntityNukeExplosionMK5.statFac(..., BombConfig.missileRadius)} plus the torex. */
        NUKE,
        /** {@code mop.typeOfHit == BLOCK}: the shell sticks and yields its cargo. */
        CARGO,
        /** 5 block non-destructive blast plus one {@code EntityMist} of the gas. */
        CHLORINE,
        /** 5 block non-destructive blast plus three phosgene mists. */
        PHOSGENE,
        /** 5 block non-destructive blast plus five mustard gas mists. */
        MUSTARD
    }

    /** One 16" shell type; the original fields of {@code ItemAmmoArty.ArtilleryShell}. */
    public static final class Shell {
        /** Original damage value / {@code itemTypes} index. */
        public final int meta;
        public final String itemId;
        public final Impact impact;
        /** {@code ExplosionVNT} size of {@code standardExplosion}, 0 when unused. */
        public final float size;
        /** {@code EntityProcessorCross.withRangeMod}, 0 when unused. */
        public final float rangeMod;
        public final boolean breaksBlocks;
        /** {@code standardCluster} child type, -1 for a shell that does not split. */
        public final int clusterType;
        public final int clusterAmount;
        public final double splitHeight;
        public final double deviation;
        /** Filled during the item registry event. */
        public Item item;
        /** Filled in the static casing table below ({@code SIXTEEN_INCH_CASE.clone().register(name)}). */
        public SpentCasing casing;

        private Shell(int meta, String itemId, Impact impact, float size, float rangeMod,
                boolean breaksBlocks) {
            this(meta, itemId, impact, size, rangeMod, breaksBlocks, -1, 0, 0D, 0D);
        }

        private Shell(int meta, String itemId, Impact impact, float size, float rangeMod,
                boolean breaksBlocks, int clusterType, int clusterAmount, double splitHeight,
                double deviation) {
            this.meta = meta;
            this.itemId = itemId;
            this.impact = impact;
            this.size = size;
            this.rangeMod = rangeMod;
            this.breaksBlocks = breaksBlocks;
            this.clusterType = clusterType;
            this.clusterAmount = clusterAmount;
            this.splitHeight = splitHeight;
            this.deviation = deviation;
        }

        public boolean isCluster() { return this.clusterType >= 0; }
    }

    /** One HIMARS pod type; the original fields of {@code ItemAmmoHIMARS.HIMARSRocket}. */
    public static final class Pod {
        /** Original damage value / {@code itemTypes} index. */
        public final int meta;
        public final String itemId;
        /** Rockets loaded from one pod item: six for a sixfold pod, one for a single pod. */
        public final int amount;
        public final Impact impact;
        public final float size;
        public final float rangeMod;
        public final boolean breaksBlocks;
        /** {@code standardMush} scale, 0 when the rocket has no mushroom. */
        public final float mushroom;
        /** Filled during the item registry event. */
        public Item item;

        private Pod(int meta, String itemId, int amount, Impact impact, float size, float rangeMod,
                boolean breaksBlocks, float mushroom) {
            this.meta = meta;
            this.itemId = itemId;
            this.amount = amount;
            this.impact = impact;
            this.size = size;
            this.rangeMod = rangeMod;
            this.breaksBlocks = breaksBlocks;
            this.mushroom = mushroom;
        }
    }

    /** {@code ItemAmmoArty.NORMAL == 0}. */
    public static final int SHELL_NORMAL = 0;
    /** {@code ItemAmmoArty.CLASSIC == 1}. */
    public static final int SHELL_CLASSIC = 1;
    /** {@code ItemAmmoArty.EXPLOSIVE == 2}. */
    public static final int SHELL_EXPLOSIVE = 2;
    /** {@code ItemAmmoArty.MINI_NUKE == 3}. */
    public static final int SHELL_MINI_NUKE = 3;
    /** {@code ItemAmmoArty.NUKE == 4}. */
    public static final int SHELL_NUKE = 4;
    /** {@code ItemAmmoArty.PHOSPHORUS == 5}. */
    public static final int SHELL_PHOSPHORUS = 5;
    /** {@code ItemAmmoArty.MINI_NUKE_MULTI == 6}. */
    public static final int SHELL_MINI_NUKE_MULTI = 6;
    /** {@code ItemAmmoArty.PHOSPHORUS_MULTI == 7}. */
    public static final int SHELL_PHOSPHORUS_MULTI = 7;
    /** {@code ItemAmmoArty.CARGO == 8}. */
    public static final int SHELL_CARGO = 8;
    /** {@code ItemAmmoArty.CHLORINE == 9}. */
    public static final int SHELL_CHLORINE = 9;
    /** {@code ItemAmmoArty.PHOSGENE == 10}. */
    public static final int SHELL_PHOSGENE = 10;
    /** {@code ItemAmmoArty.MUSTARD == 11}. */
    public static final int SHELL_MUSTARD = 11;

    /** {@code ItemAmmoHIMARS.SMALL == 0}. */
    public static final int POD_SMALL = 0;
    /** {@code ItemAmmoHIMARS.LARGE == 1}. */
    public static final int POD_LARGE = 1;
    /** {@code ItemAmmoHIMARS.SMALL_HE == 2}. */
    public static final int POD_SMALL_HE = 2;
    /** {@code ItemAmmoHIMARS.SMALL_WP == 3}. */
    public static final int POD_SMALL_WP = 3;
    /** {@code ItemAmmoHIMARS.SMALL_TB == 4}. */
    public static final int POD_SMALL_TB = 4;
    /** {@code ItemAmmoHIMARS.LARGE_TB == 5}. */
    public static final int POD_LARGE_TB = 5;
    /** {@code ItemAmmoHIMARS.SMALL_MINI_NUKE == 6}. */
    public static final int POD_SMALL_MINI_NUKE = 6;
    /** {@code ItemAmmoHIMARS.SMALL_LAVA == 7}. */
    public static final int POD_SMALL_LAVA = 7;

    /** The twelve shell types, in the original {@code itemTypes} order. */
    public static final Shell[] SHELLS = {
            new Shell(SHELL_NORMAL, "ammo_arty", Impact.STANDARD, 10F, 3F, false),
            new Shell(SHELL_CLASSIC, "ammo_arty_classic", Impact.STANDARD, 15F, 5F, false),
            new Shell(SHELL_EXPLOSIVE, "ammo_arty_he", Impact.STANDARD, 15F, 3F, true),
            new Shell(SHELL_MINI_NUKE, "ammo_arty_mini_nuke", Impact.MINI_NUKE, 0F, 0F, true),
            new Shell(SHELL_NUKE, "ammo_arty_nuke", Impact.NUKE, 0F, 0F, true),
            new Shell(SHELL_PHOSPHORUS, "ammo_arty_phosphorus", Impact.PHOSPHORUS, 10F, 3F, false),
            new Shell(SHELL_MINI_NUKE_MULTI, "ammo_arty_mini_nuke_multi", Impact.MINI_NUKE, 0F, 0F,
                    true, SHELL_MINI_NUKE, 5, 300D, 5D),
            new Shell(SHELL_PHOSPHORUS_MULTI, "ammo_arty_phosphorus_multi", Impact.PHOSPHORUS, 10F,
                    3F, false, SHELL_PHOSPHORUS, 10, 300D, 5D),
            new Shell(SHELL_CARGO, "ammo_arty_cargo", Impact.CARGO, 0F, 0F, false),
            new Shell(SHELL_CHLORINE, "ammo_arty_chlorine", Impact.CHLORINE, 0F, 0F, false),
            new Shell(SHELL_PHOSGENE, "ammo_arty_phosgene", Impact.PHOSGENE, 0F, 0F, false),
            new Shell(SHELL_MUSTARD, "ammo_arty_mustard_gas", Impact.MUSTARD, 0F, 0F, false)};

    /** The eight pod types, in the original {@code itemTypes} order. */
    public static final Pod[] PODS = {
            new Pod(POD_SMALL, "ammo_himars_standard", 6, Impact.STANDARD, 20F, 3F, false, 0F),
            new Pod(POD_LARGE, "ammo_himars_single", 1, Impact.STANDARD, 50F, 5F, true, 0F),
            new Pod(POD_SMALL_HE, "ammo_himars_standard_he", 6, Impact.STANDARD, 20F, 3F, true, 0F),
            new Pod(POD_SMALL_WP, "ammo_himars_standard_wp", 6, Impact.PHOSPHORUS, 20F, 3F, false, 15F),
            new Pod(POD_SMALL_TB, "ammo_himars_standard_tb", 6, Impact.STANDARD, 20F, 10F, true, 20F),
            new Pod(POD_LARGE_TB, "ammo_himars_single_tb", 1, Impact.STANDARD, 50F, 12F, true, 35F),
            new Pod(POD_SMALL_MINI_NUKE, "ammo_himars_standard_mini_nuke", 6, Impact.MINI_NUKE, 0F, 0F,
                    true, 0F),
            new Pod(POD_SMALL_LAVA, "ammo_himars_standard_lava", 6, Impact.STANDARD, 20F, 3F, true, 0F)};

    /**
     * {@code TileEntityTurretSentry.configs}: {@code XFactory9mm.p9_sp/fmj/jhp/ap}, in the original
     * order. {@code TileEntityTurretSentryDamaged} hardcodes {@code p9_fmj}.
     */
    public static final List<BulletConfig> SENTRY = List.of(Guns3Registration.P9_SP,
            Guns3Registration.P9_FMJ, Guns3Registration.P9_JHP, Guns3Registration.P9_AP);

    /** {@code TileEntityTurretSentryDamaged}: {@code XFactory9mm.p9_fmj}. */
    public static final BulletConfig SENTRY_DAMAGED = Guns3Registration.P9_FMJ;

    static {
        /* ItemAmmoArty.SIXTEEN_INCH_CASE and the per-shell colour table. */
        SpentCasing sixteenInch = new SpentCasing(CasingType.STRAIGHT).setScale(15F, 15F, 10F)
                .setupSmoke(1F, 1D, 200, 60).setMaxAge(300).setBounceMotion(1F, 0.5F);
        for (Shell shell : SHELLS) {
            int color = switch (shell.meta) {
                case SHELL_MINI_NUKE, SHELL_NUKE, SHELL_MINI_NUKE_MULTI, SHELL_PHOSGENE,
                        SHELL_MUSTARD -> SpentCasing.COLOR_CASE_16INCH_NUKE;
                case SHELL_PHOSPHORUS, SHELL_PHOSPHORUS_MULTI -> SpentCasing.COLOR_CASE_16INCH_PHOS;
                default -> SpentCasing.COLOR_CASE_16INCH;
            };
            shell.casing = sixteenInch.clone().register(shell.itemId).setColor(color);
        }
    }

    @Nullable
    public static Shell shellOf(@Nullable Item item) {
        if (item == null) return null;
        for (Shell shell : SHELLS) if (shell.item == item) return shell;
        return null;
    }

    @Nullable
    public static Pod podOf(@Nullable Item item) {
        if (item == null) return null;
        for (Pod pod : PODS) if (pod.item == item) return pod;
        return null;
    }

    @Nullable
    public static Shell shellById(int id) {
        return id < 0 || id >= SHELLS.length ? null : SHELLS[id];
    }

    @Nullable
    public static Pod podById(int id) {
        return id < 0 || id >= PODS.length ? null : PODS[id];
    }

    private Turret2Ammo() { }
}
