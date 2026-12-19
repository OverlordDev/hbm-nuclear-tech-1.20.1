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
        if (gunPath.startsWith("gun_minigun")) return new double[]{0, 3, -6};
        if (gunPath.equals("gun_carbine")) return new double[]{0, -1, -2};
        if (gunPath.startsWith("gun_maresleg")) return new double[]{0, 0, -4};
        return new double[]{0, 0, 0};
    }

    /** Model-space pivot of the LIFT rotation; the carbine renderer uses (0, 0, -2). */
    public static double[] liftPivot(String gunPath) {
        if (gunPath.equals("gun_carbine")) return new double[]{0, 0, -2};
        if (gunPath.startsWith("gun_maresleg")) return new double[]{0, 0, -4};
        return new double[]{0, 0, 0};
    }

    /** Advances the barrel angle while firing and otherwise keeps it, wrapped to 0..359. */
    public static int advanceSpin(int angle, boolean firing, float deltaSeconds) {
        if (!firing || deltaSeconds <= 0F) return Math.floorMod(angle, 360);
        return Math.floorMod(angle + Math.round(BARREL_DEGREES_PER_SECOND * deltaSeconds), 360);
    }

    private GunPartAnimation() { }
}
