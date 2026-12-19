package com.hbm.port.weapon;

/**
 * Pure math for the per-part gun motions that the original Sedna renderers read from
 * {@code HbmAnimations} keyframes. The port currently animates the spinning barrels; the full
 * per-gun keyframe bus is not ported.
 */
public final class GunPartAnimation {
    /** The minigun barrels spin two full turns per second while the gun is cycling. */
    public static final float BARREL_DEGREES_PER_SECOND = 720F;

    /** Joint angles of the sexy belt, unloaded and loaded, from {@code ItemRenderSexy}. */
    public static final double[] ANGLES_LOADED = {0, 0, 20, 20, 50, 60, 70};
    public static final double[] ANGLES_UNLOADED = {0, -10, -50, -60, -60, 0, 0};
    /** Distance between two shells of the belt in model units. */
    public static final double SHELL_DISTANCE = 0.4375D;

    /**
     * The belt chain of {@code ItemRenderSexy}: starting at the original (17/16, -26/16) and
     * angle 0, each of the seven shells is placed and the joint angle is interpolated between
     * the unloaded and loaded arrays by {@code reloadProgress}. Returns {x, y, zAngle} per shell.
     */
    public static double[][] shellChain(double reloadProgress) {
        double[][] shells = new double[ANGLES_LOADED.length][3];
        double x = 0.0625D * 17D;
        double y = 0.0625D * -26D;
        double angle = 0D;
        double vx = 0D;
        double vy = SHELL_DISTANCE;
        for (int i = 0; i < shells.length; i++) {
            shells[i][0] = x;
            shells[i][1] = y;
            shells[i][2] = angle - 90D;
            double delta = ANGLES_UNLOADED[i] + (ANGLES_LOADED[i] - ANGLES_UNLOADED[i]) * reloadProgress;
            angle += delta;
            double theta = Math.toRadians(-delta);
            double nx = vx * Math.cos(theta) - vy * Math.sin(theta);
            double ny = vx * Math.sin(theta) + vy * Math.cos(theta);
            vx = nx;
            vy = ny;
            x += vx;
            y += vy;
        }
        return shells;
    }

    /**
     * Model-space pivot of the EQUIP rotation, copied from the original first-person renderers:
     * the minigun uses (0, 3, -6) and the carbine (0, -1, -2). Guns not reviewed yet use the origin.
     */
    public static double[] equipPivot(String gunPath) {
        return new double[]{equip(0, gunPath), equip(1, gunPath), equip(2, gunPath)};
    }

    /** Axis (0 X, 1 Y, 2 Z) the original EQUIP rotation uses for this gun. */
    public static int equipAxis(String gunPath) { return (int) equip(3, gunPath); }

    /** Sign the original applies to the EQUIP angle (renderers use both +X and -X). */
    public static double equipSign(String gunPath) { return equip(4, gunPath); }

    private static double equip(int field, String gunPath) {
        double[] values = EQUIP.getOrDefault(gunPath, EQUIP_DEFAULT);
        if (field != 4 && values == EQUIP_DEFAULT) {
            for (java.util.Map.Entry<String, double[]> entry : EQUIP.entrySet()) {
                if (gunPath.startsWith(entry.getKey())) { values = entry.getValue(); break; }
            }
        }
        return values[field];
    }

    private static final double[] EQUIP_DEFAULT = {0, 0, 0, 0, 1};
    /** Gun id prefix to {pivotX, pivotY, pivotZ, axis, sign}, from the original renderers. */
    private static final java.util.Map<String, double[]> EQUIP = new java.util.HashMap<>();
    static {
        EQUIP.put("gun_minigun", new double[]{0, 3, -6, 0, 1});
        EQUIP.put("gun_carbine", new double[]{0, -1, -2, 0, 1});
        EQUIP.put("gun_maresleg", new double[]{0, 0, -4, 0, -1});
        EQUIP.put("gun_am180", new double[]{0, -2, -6, 0, 1});
        EQUIP.put("gun_amat", new double[]{0, -3, -8, 0, 1});
        EQUIP.put("gun_light_revolver_atlas", new double[]{0, 0, -7, 0, -1});
        EQUIP.put("gun_charge_thrower", new double[]{0, 0, -7, 0, -1});
        EQUIP.put("gun_chemthrower", new double[]{0, -2, -4, 0, -1});
        EQUIP.put("gun_light_revolver_dani", new double[]{0, -2, -2, 0, -1});
        EQUIP.put("gun_double_barrel", new double[]{0, 0, -4, 0, -1});
        EQUIP.put("gun_drill", new double[]{0, 2, -6, 0, 1});
        EQUIP.put("gun_eott", new double[]{0, 1, -2.25, 0, 1});
        EQUIP.put("gun_fatman", new double[]{0, 1, -2, 0, 1});
        EQUIP.put("gun_flamer", new double[]{0, 2, -6, 0, -1});
        EQUIP.put("gun_flaregun", new double[]{0, 0, -8, 0, -1});
        EQUIP.put("gun_fliegerfaust", new double[]{0, 0, 1, 0, 1});
        EQUIP.put("gun_folly", new double[]{0, 1, -4, 0, -1});
        EQUIP.put("gun_g3", new double[]{0, -2, -6, 0, 1});
        EQUIP.put("gun_greasegun", new double[]{0, -3, -3, 0, 1});
        EQUIP.put("gun_hangman", new double[]{0, -4, -10, 0, 1});
        EQUIP.put("gun_henry", new double[]{0, 2, -4, 0, -1});
        EQUIP.put("gun_lag", new double[]{4, -4, 0, 2, -1});
        EQUIP.put("gun_laser_pistol", new double[]{0, -1, -6, 0, 1});
        EQUIP.put("gun_lasrifle", new double[]{0, -1, -6, 0, 1});
        EQUIP.put("gun_liberator", new double[]{0, -1, -3, 0, 1});
        EQUIP.put("gun_m2", new double[]{0, 1, -2.25, 0, 1});
        EQUIP.put("gun_mas36", new double[]{0, -3, -3, 0, 1});
        EQUIP.put("gun_mk108", new double[]{0, -1, -8, 0, 1});
        EQUIP.put("gun_missile_launcher", new double[]{0, -2, -2, 0, 1});
        EQUIP.put("gun_n_i_4_n_i", new double[]{0, 0, -2.25, 0, 1});
        EQUIP.put("gun_panzerschreck", new double[]{0, -1, -1, 0, 1});
        EQUIP.put("gun_quadro", new double[]{0, -1, -1, 0, 1});
        EQUIP.put("gun_stg77", new double[]{0, -1, -4, 0, 1});
        EQUIP.put("gun_autoshotgun_sexy", new double[]{0, -1, -8, 0, 1});
        EQUIP.put("gun_autoshotgun", new double[]{0, -2, -6, 0, 1});
        EQUIP.put("gun_star_f", new double[]{0, -2, -8, 0, 1});
        EQUIP.put("gun_stinger", new double[]{0, -1, -1, 0, 1});
        EQUIP.put("gun_tau", new double[]{0, -1, -4, 0, 1});
    }

    /** Model-space pivot of the LIFT rotation; the carbine renderer uses (0, 0, -2). */
    public static double[] liftPivot(String gunPath) {
        if (gunPath.startsWith("gun_maresleg")) return new double[]{0, 0, -4};
        if (gunPath.startsWith("gun_henry")) return new double[]{0, -4, 4};
        if (gunPath.startsWith("gun_greasegun")) return new double[]{0, -3, -3};
        if (gunPath.startsWith("gun_liberator")) return new double[]{0, -3, -3};
        if (gunPath.startsWith("gun_mas36")) return new double[]{0, -3, -3};
        if (gunPath.startsWith("gun_g3")) return new double[]{0, 0, -4};
        if (gunPath.startsWith("gun_stg77")) return new double[]{0, 0, -4};
        if (gunPath.startsWith("gun_double_barrel")) return new double[]{0, 0, -4};
        if (gunPath.startsWith("gun_autoshotgun")) return new double[]{0, 0, -4};
        if (gunPath.startsWith("gun_mk108")) return new double[]{0, 1, -4};
        if (gunPath.startsWith("gun_laser_pistol")) return new double[]{0, 2, -2};
        if (gunPath.startsWith("gun_carbine")) return new double[]{0, 0, -2};
        return new double[]{0, 0, 0};
    }

    /** Advances the barrel angle while firing and otherwise keeps it, wrapped to 0..359. */
    public static int advanceSpin(int angle, boolean firing, float deltaSeconds) {
        if (!firing || deltaSeconds <= 0F) return Math.floorMod(angle, 360);
        return Math.floorMod(angle + Math.round(BARREL_DEGREES_PER_SECOND * deltaSeconds), 360);
    }

    private GunPartAnimation() { }
}
