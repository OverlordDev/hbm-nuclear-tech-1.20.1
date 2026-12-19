package com.hbm.port.weapon;

/**
 * Pure math for the per-part gun motions that the original Sedna renderers read from
 * {@code HbmAnimations} keyframes. The port currently animates the spinning barrels; the full
 * per-gun keyframe bus is not ported.
 */
public final class GunPartAnimation {
    /** The minigun barrels spin two full turns per second while the gun is cycling. */
    public static final float BARREL_DEGREES_PER_SECOND = 720F;

    /** Advances the barrel angle while firing and otherwise keeps it, wrapped to 0..359. */
    public static int advanceSpin(int angle, boolean firing, float deltaSeconds) {
        if (!firing || deltaSeconds <= 0F) return Math.floorMod(angle, 360);
        return Math.floorMod(angle + Math.round(BARREL_DEGREES_PER_SECOND * deltaSeconds), 360);
    }

    private GunPartAnimation() { }
}
