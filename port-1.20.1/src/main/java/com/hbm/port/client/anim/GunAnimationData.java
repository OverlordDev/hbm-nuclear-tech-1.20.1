package com.hbm.port.client.anim;

/**
 * Per-gun animation buses, ported from the {@code XFactory*} weapon classes.
 *
 * <p>The port currently carries the minigun family ({@code XFactory762mm.LAMBDA_MINIGUN_ANIMS}):
 * EQUIP, CYCLE, CYCLE_DRY, RELOAD and INSPECT. The remaining guns are added here as their factory
 * definitions are ported; the bus evaluation itself is the ported animation core.</p>
 */
public final class GunAnimationData {
    /** {@code GunAnimation} names of the original state machine. */
    public static final String EQUIP = "EQUIP";
    public static final String CYCLE = "CYCLE";
    public static final String CYCLE_DRY = "CYCLE_DRY";
    public static final String RELOAD = "RELOAD";
    public static final String INSPECT = "INSPECT";

    /** The animation for one gun and animation type, or null when the gun has none. */
    public static BusAnimation forGun(String gunId, String type, boolean aiming) {
        if (!isMinigun(gunId)) return null;
        return switch (type) {
            case EQUIP -> new BusAnimation().addBus("EQUIP", new BusAnimationSequence()
                    .addPos(45, 0, 0, 0).addPos(0, 0, 0, 1000, BusAnimationKeyframe.IType.SIN_FULL));
            case CYCLE -> new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence()
                            .addPos(0, 0, aiming ? -0.25 : -0.5, 0)
                            .addPos(0, 0, aiming ? -0.25 : -0.5, 100)
                            .addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("ROTATE", new BusAnimationSequence()
                            .addPos(0, 0, 60, 50).addPos(0, 0, 720, 1000, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE_DRY -> new BusAnimation().addBus("ROTATE", new BusAnimationSequence()
                    .addPos(0, 0, 60, 50).addPos(0, 0, 720, 1000, BusAnimationKeyframe.IType.SIN_DOWN));
            case RELOAD -> new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence()
                            .addPos(-15, 0, 0, 250, BusAnimationKeyframe.IType.SIN_DOWN)
                            .addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("ROTATE", new BusAnimationSequence()
                            .addPos(0, 0, 60, 50).addPos(0, 0, 720, 1000, BusAnimationKeyframe.IType.SIN_DOWN));
            case INSPECT -> new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence()
                            .addPos(3, 0, 0, 150, BusAnimationKeyframe.IType.SIN_DOWN)
                            .addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("ROTATE", new BusAnimationSequence()
                            .addPos(0, 0, -720, 1000, BusAnimationKeyframe.IType.SIN_DOWN));
            default -> null;
        };
    }

    public static boolean isMinigun(String gunId) {
        return gunId.startsWith("gun_minigun");
    }

    private GunAnimationData() { }
}
