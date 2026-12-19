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
    public static final String RELOAD_CYCLE = "RELOAD_CYCLE";
    public static final String RELOAD_END = "RELOAD_END";
    public static final String JAMMED = "JAMMED";
    public static final String ALT_CYCLE = "ALT_CYCLE";
    public static final String SPINUP = "SPINUP";

    /** The animation for one gun and animation type, or null when the gun has none. */
    public static BusAnimation forGun(String gunId, String type, boolean aiming, int magCount) {
        if (gunId.equals("gun_mas36")) return mas36(type, aiming, magCount);
        if (gunId.equals("gun_uzi") || gunId.equals("gun_uzi_akimbo")) return uzi(type, aiming, magCount);
        if (gunId.equals("gun_greasegun")) return greasegun(type, aiming, magCount);
        if (gunId.equals("gun_spas12")) return spas(type, magCount);
        if (gunId.equals("gun_tau")) return tau(type);
        if (gunId.equals("gun_lasrifle")) return lasrifle(type);
        if (gunId.startsWith("gun_laser_pistol")) return laserPistol(type);
        if (gunId.equals("gun_debug")) return debugGun(type);
        if (gunId.equals("gun_pa_melee")) return paMelee(type);
        if (gunId.equals("gun_bolter")) return bolter(type);
        if (gunId.equals("gun_amat")) return amat(type);
        if (gunId.equals("gun_mk108")) return mk108(type, magCount);
        if (gunId.equals("gun_flaregun")) return flaregun(type);
        if (gunId.equals("gun_m2")) return m2(type);
        if (gunId.equals("gun_chemthrower")) return chemthrower(type);
        if (gunId.equals("gun_drill")) return drill(type, 0D, 0D, 0D);
        if (gunId.equals("gun_missile_launcher") || gunId.equals("gun_missile_launcher_laser")) {
            return missileLauncher(type);
        }
        if (gunId.equals("gun_fliegerfaust")) return fliegerfaust(type, magCount);
        if (gunId.equals("gun_quadro")) return quadro(type);
        if (gunId.equals("gun_panzerschreck")) return panzerschreck(type, magCount);
        if (gunId.equals("gun_folly")) return folly(type);
        if (gunId.equals("gun_fatman")) return fatman(type);
        if (gunId.equals("gun_n_i_4_n_i")) return ni4ni(type, aiming);
        if (gunId.equals("gun_coilgun")) return coilgun(type, aiming);
        if (gunId.equals("gun_tesla_cannon")) return tesla(type, magCount, aiming);
        if (gunId.equals("gun_light_revolver_atlas")) return atlas(type);
        if (gunId.equals("gun_light_revolver_dani")) return dani(type);
        if (gunId.equals("gun_heavy_revolver") || gunId.equals("gun_heavy_revolver_lilmac")) return lilmac(type);
        if (gunId.equals("gun_pepperbox")) return pepperbox(type);
        if (gunId.equals("gun_hangman")) return hangman(type);
        if (gunId.equals("gun_g3")) return g3(type, magCount, aiming);
        if (gunId.equals("gun_henry") || gunId.equals("gun_henry_lincoln")
                || gunId.equals("gun_henry_counter")) return henry(type, magCount);
        if (gunId.equals("gun_carbine")) return carbine(type, magCount, aiming);
        if (gunId.equals("gun_lag")) return lag(type);
        if (gunId.equals("gun_am180")) return am180(type);
        if (gunId.equals("gun_liberator")) return liberator(type, magCount);
        if (gunId.equals("gun_autoshotgun") || gunId.equals("gun_autoshotgun_shredder")) return shredder(type);
        if (gunId.equals("gun_autoshotgun_sexy")) return sexy(type, magCount);
        if (gunId.equals("gun_maresleg")) return maresleg(type, magCount);
        if (gunId.equals("gun_star_f") || gunId.equals("gun_star_f_akimbo")) return starF(type, magCount, aiming);
        if (gunId.equals("gun_double_barrel") || gunId.equals("gun_double_barrel_sacred_dragon")) return doubleBarrel(type);
        if (gunId.equals("gun_maresleg_akimbo") || gunId.equals("gun_maresleg_short")
                || gunId.equals("gun_maresleg_broken")) return mareslegShort(type, magCount);
        if (gunId.equals("gun_stg77")) return stg77(type, aiming);
        if (gunId.equals("gun_congolake")) return congolake(type, magCount);
        if (gunId.equals("gun_flamer") || gunId.equals("gun_flamer_daybreaker")
                || gunId.equals("gun_flamer_topaz")) return flamer(type);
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

    /** {@code XFactory762mm.LAMBDA_MAS36_ANIMS}. */
    private static BusAnimation mas36(String type, boolean aiming, int magCount) {
        double turn = -90;
        double pullAmount = aiming ? -1D : -1.5D;
        return switch (type) {
            case EQUIP -> new BusAnimation()
                    .addBus("STOCK", new BusAnimationSequence().setPos(-158, 0, 0).hold(500)
                            .addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("EQUIP", new BusAnimationSequence().setPos(45, 0, 0)
                            .addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).hold(500)
                            .addPos(1, 0, 0, 100, BusAnimationKeyframe.IType.SIN_DOWN)
                            .addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL));
            case CYCLE -> new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence()
                            .addPos(0, 0, -0.5, 50, BusAnimationKeyframe.IType.SIN_DOWN)
                            .addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("BOLT_TURN", new BusAnimationSequence().hold(250).addPos(0, 0, turn, 150)
                            .hold(700).addPos(0, 0, 0, 150))
                    .addBus("BOLT_PULL", new BusAnimationSequence().hold(350)
                            .addPos(0, 0, pullAmount, 250, BusAnimationKeyframe.IType.SIN_UP).hold(250)
                            .addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.LINEAR))
                    .addBus("LIFT", new BusAnimationSequence().hold(600)
                            .addPos(-3, 0, 0, 150, BusAnimationKeyframe.IType.SIN_DOWN).hold(300)
                            .addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("BULLET", magCount <= 1
                            ? new BusAnimationSequence().setPos(-100, 0, 0)
                            : new BusAnimationSequence().hold(850)
                                    .addPos(0, 0.1875, 1.5, 200, BusAnimationKeyframe.IType.LINEAR));
            case CYCLE_DRY -> new BusAnimation()
                    .addBus("BOLT_TURN", new BusAnimationSequence().hold(250).addPos(0, 0, turn, 150)
                            .hold(700).addPos(0, 0, 0, 150))
                    .addBus("BOLT_PULL", new BusAnimationSequence().hold(350)
                            .addPos(0, 0, pullAmount, 250, BusAnimationKeyframe.IType.SIN_UP).hold(250)
                            .addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.LINEAR))
                    .addBus("LIFT", new BusAnimationSequence().hold(600)
                            .addPos(-3, 0, 0, 150, BusAnimationKeyframe.IType.SIN_DOWN).hold(300)
                            .addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("BULLET", new BusAnimationSequence().setPos(-100, 0, 0));
            case RELOAD -> new BusAnimation()
                    .addBus("BOLT_TURN", new BusAnimationSequence().addPos(0, 0, turn, 150)
                            .holdUntil(2000).addPos(0, 0, 0, 150))
                    .addBus("BOLT_PULL", new BusAnimationSequence().hold(100)
                            .addPos(0, 0, -1.5D, 250, BusAnimationKeyframe.IType.SIN_UP).holdUntil(1800)
                            .addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.LINEAR))
                    .addBus("BULLET", new BusAnimationSequence().setPos(-100, 0, 0).holdUntil(1200)
                            .setPos(0, 0, 0).hold(600)
                            .addPos(0, 0.1875, 1.5, 200, BusAnimationKeyframe.IType.LINEAR))
                    .addBus("LIFT", new BusAnimationSequence().hold(200)
                            .addPos(30, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).holdUntil(1200)
                            .addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("SHOW_CLIP", new BusAnimationSequence().setPos(1, 1, 1))
                    .addBus("CLIP", new BusAnimationSequence().setPos(2, -3, 0).hold(250)
                            .addPos(0.5, 1, 0, 500, BusAnimationKeyframe.IType.SIN_DOWN)
                            .addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL).hold(400)
                            .addPos(-0.5, 0.5, 0, 150)
                            .addPos(-3, -3, 0, 250, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("BULLETS", new BusAnimationSequence().setPos(2, -3, 0).hold(250)
                            .addPos(0.5, 1, 0, 500, BusAnimationKeyframe.IType.SIN_DOWN)
                            .addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL).hold(150)
                            .addPos(0, -1.5, 0, 250, BusAnimationKeyframe.IType.SIN_DOWN));
            case "JAMMED" -> new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().hold(250)
                            .addPos(-15, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).holdUntil(1650)
                            .addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("BOLT_TURN", new BusAnimationSequence().hold(250).addPos(0, 0, turn, 150)
                            .holdUntil(1250).addPos(0, 0, 0, 150))
                    .addBus("BOLT_PULL", new BusAnimationSequence().hold(350)
                            .addPos(0, 0, pullAmount, 250, BusAnimationKeyframe.IType.SIN_UP)
                            .addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.LINEAR)
                            .addPos(0, 0, pullAmount, 250, BusAnimationKeyframe.IType.SIN_UP)
                            .addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.LINEAR));
            case INSPECT -> new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().hold(350)
                            .addPos(-3, 0, 0, 150, BusAnimationKeyframe.IType.SIN_DOWN).holdUntil(1050)
                            .addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("BOLT_TURN", new BusAnimationSequence().addPos(0, 0, turn, 150)
                            .holdUntil(1050).addPos(0, 0, 0, 150))
                    .addBus("BOLT_PULL", new BusAnimationSequence().hold(100)
                            .addPos(0, 0, -1D, 250, BusAnimationKeyframe.IType.SIN_UP).hold(500)
                            .addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.LINEAR))
                    .addBus("BULLET", magCount == 0
                            ? new BusAnimationSequence().setPos(-100, 0, 0)
                            : new BusAnimationSequence().setPos(0, 0.1875, 1.5).hold(100)
                                    .addPos(0, 0.125, 0.5, 250, BusAnimationKeyframe.IType.SIN_UP).hold(500)
                                    .addPos(0, 0.1875, 1.5, 200, BusAnimationKeyframe.IType.LINEAR));
            default -> null;
        };
    }

    /** {@code XFactory9mm.LAMBDA_UZI_ANIMS}. */
    private static BusAnimation uzi(String type, boolean aiming, int magCount) {
        boolean empty = magCount <= 0;
        return switch (type) {
            case EQUIP -> new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(80, 0, 0, 0)
                            .addPos(80, 0, 0, 500).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("STOCKBACK", new BusAnimationSequence().addPos(-200, 0, 0, 0)
                            .addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("STOCKFRONT", new BusAnimationSequence().addPos(180, 0, 0, 0)
                            .addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL));
            case CYCLE -> new BusAnimation().addBus("RECOIL", new BusAnimationSequence()
                    .addPos(0, 0, aiming ? -0.5 : -0.75, 25, BusAnimationKeyframe.IType.SIN_DOWN)
                    .addPos(0, 0, 0, 75, BusAnimationKeyframe.IType.SIN_FULL));
            case CYCLE_DRY -> new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().addPos(0, 0, 0, 250)
                            .addPos(-25, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(-25, 0, 0, 500).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("SLIDE", new BusAnimationSequence().addPos(0, 0, 0, 500)
                            .addPos(0, 0, -2, 150, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, 0, 50, BusAnimationKeyframe.IType.SIN_UP));
            case RELOAD -> new BusAnimation()
                    .addBus("MAG", new BusAnimationSequence().addPos(0, 0, 0, 250)
                            .addPos(0, -10, 0, 250, BusAnimationKeyframe.IType.SIN_UP)
                            .addPos(0, -10, 0, 750).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_DOWN))
                    .addBus("LIFT", new BusAnimationSequence()
                            .addPos(-25, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(-25, 0, 0, 2000).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("SLIDE", new BusAnimationSequence().addPos(0, 0, 0, 2000)
                            .addPos(0, 0, -2, 150, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, 0, 50, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("BULLET", new BusAnimationSequence()
                            .addPos(empty ? 0 : 1, 0, 0, 0).addPos(empty ? 0 : 1, 0, 0, 500)
                            .addPos(1, 0, 0, 0));
            case "JAMMED" -> new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().addPos(0, 0, 0, 500)
                            .addPos(-25, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(-25, 0, 0, 1250).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("SLIDE", new BusAnimationSequence().addPos(0, 0, 0, 1000)
                            .addPos(0, 0, -2, 150, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, 0, 50, BusAnimationKeyframe.IType.SIN_UP)
                            .addPos(0, 0, 0, 500)
                            .addPos(0, 0, -2, 150, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, 0, 50, BusAnimationKeyframe.IType.SIN_UP));
            case INSPECT -> new BusAnimation()
                    .addBus("YEET", new BusAnimationSequence().addPos(0, -1, 0, 100)
                            .addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_UP)
                            .addPos(0, 12, 0, 350, BusAnimationKeyframe.IType.SIN_DOWN)
                            .addPos(0, 0, 0, 350, BusAnimationKeyframe.IType.SIN_UP)
                            .addPos(0, -1, 0, 50, BusAnimationKeyframe.IType.SIN_DOWN)
                            .addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("SPEEN", new BusAnimationSequence().addPos(0, 0, 0, 250)
                            .addPos(-360, 0, 0, 600));
            default -> null;
        };
    }

    /** {@code XFactory9mm.LAMBDA_GREASEGUN_ANIMS}. */
    private static BusAnimation greasegun(String type, boolean aiming, int magCount) {
        boolean empty = magCount <= 0;
        return switch (type) {
            case EQUIP -> new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(80, 0, 0, 0)
                            .addPos(80, 0, 0, 500).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("STOCK", new BusAnimationSequence().addPos(0, 0, -4, 0)
                            .addPos(0, 0, -4, 200).addPos(0, 0, 0, 300, BusAnimationKeyframe.IType.SIN_FULL));
            case CYCLE -> new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence()
                            .addPos(0, 0, aiming ? -0.25 : -0.5, 50, BusAnimationKeyframe.IType.SIN_DOWN)
                            .addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("FLAP", new BusAnimationSequence()
                            .addPos(0, 0, 15, 100, BusAnimationKeyframe.IType.SIN_DOWN)
                            .addPos(0, 0, -5, 100, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, 0, 50, BusAnimationKeyframe.IType.SIN_FULL));
            case CYCLE_DRY -> new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().addPos(0, 0, 0, 500)
                            .addPos(-25, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(-25, 0, 0, 750).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("TURN", new BusAnimationSequence().addPos(0, 0, 0, 500)
                            .addPos(0, 0, -45, 250, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, -45, 750).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("HANDLE", new BusAnimationSequence().addPos(0, 0, 0, 500)
                            .addPos(0, 0, 0, 250).addPos(-90, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL));
            case RELOAD -> new BusAnimation()
                    .addBus("MAG", new BusAnimationSequence()
                            .addPos(0, -8, 0, 250, BusAnimationKeyframe.IType.SIN_UP)
                            .addPos(0, -8, 0, 750).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_DOWN))
                    .addBus("LIFT", new BusAnimationSequence().addPos(0, 0, 0, 500)
                            .addPos(-25, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(-25, 0, 0, 1750).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("TURN", new BusAnimationSequence().addPos(0, 0, 0, 1750)
                            .addPos(0, 0, -45, 250, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, -45, 500).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("HANDLE", new BusAnimationSequence().addPos(0, 0, 0, 2000)
                            .addPos(-90, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("BULLET", new BusAnimationSequence()
                            .addPos(empty ? 1 : 0, 0, 0, 0).addPos(0, 0, 0, 1000));
            case "JAMMED" -> new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().addPos(0, 0, 0, 500)
                            .addPos(-25, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(-25, 0, 0, 1500).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("TURN", new BusAnimationSequence().addPos(0, 0, 0, 500)
                            .addPos(0, 0, -45, 250, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, -45, 1500).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("HANDLE", new BusAnimationSequence().addPos(0, 0, 0, 500)
                            .addPos(0, 0, 0, 250).addPos(-90, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, 0, 250).addPos(-90, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL));
            case INSPECT -> new BusAnimation()
                    .addBus("TURN", new BusAnimationSequence().addPos(0, 0, -45, 150)
                            .addPos(0, 0, 45, 150).addPos(0, 0, 45, 50).addPos(0, 0, 0, 250)
                            .addPos(0, 0, 0, 500).addPos(0, 0, 45, 150).addPos(0, 0, -45, 150)
                            .addPos(0, 0, 0, 150))
                    .addBus("FLAP", new BusAnimationSequence().addPos(0, 0, 0, 300)
                            .addPos(0, 0, 180, 150).addPos(0, 0, 180, 850).addPos(0, 0, 0, 150));
            default -> null;
        };
    }

    private static final java.util.Map<String, BusAnimation> SPAS =
            AnimationLoader.load("hbm", "models/weapons/animations/spas12.json");
    private static final java.util.Map<String, BusAnimation> LAG =
            AnimationLoader.load("hbm", "models/weapons/animations/lag.json");

    /** {@code XFactory12ga.LAMBDA_SPAS_ANIMS}: most buses come from {@code spas12.json}. */
    private static BusAnimation spas(String type, int magCount) {
        return switch (type) {
            case EQUIP -> new BusAnimation().addBus("EQUIP", new BusAnimationSequence()
                    .addPos(-60, 0, 0, 0).addPos(0, 0, -3, 500, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE -> SPAS.get("Fire");
            case CYCLE_DRY -> SPAS.get("FireDry");
            case "ALT_CYCLE" -> SPAS.get("FireAlt");
            case RELOAD -> SPAS.get(magCount <= 0 ? "ReloadEmptyStart" : "ReloadStart");
            case "RELOAD_CYCLE" -> SPAS.get("Reload");
            case "RELOAD_END" -> SPAS.get("ReloadEnd");
            case "JAMMED" -> SPAS.get("Jammed");
            case INSPECT -> SPAS.get("Inspect");
            default -> null;
        };
    }

    /** {@code XFactory9mm.LAMBDA_LAG_ANIMS}: buses come from {@code lag.json} (except EQUIP). */
    private static BusAnimation lag(String type) {
        return switch (type) {
            case EQUIP -> new BusAnimation().addBus("EQUIP", new BusAnimationSequence()
                    .addPos(-90, 0, 0, 0).addPos(0, 0, 0, 350, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE -> LAG.get("Firing");
            case CYCLE_DRY -> LAG.get("Dryfire");
            case RELOAD -> LAG.get("Reload");
            case "JAMMED" -> LAG.get("Jam");
            case INSPECT -> LAG.get("Inspect");
            default -> null;
        };
    }

    private static final java.util.Map<String, BusAnimation> AM180 =
            AnimationLoader.load("hbm", "models/weapons/animations/am180.json");
    private static final java.util.Map<String, BusAnimation> STG77 =
            AnimationLoader.load("hbm", "models/weapons/animations/stg77.json");
    private static final java.util.Map<String, BusAnimation> CONGOLAKE =
            AnimationLoader.load("hbm", "models/weapons/animations/congolake.json");
    private static final java.util.Map<String, BusAnimation> FLAMETHROWER =
            AnimationLoader.load("hbm", "models/weapons/animations/flamethrower.json");

    /** {@code XFactory22lr.LAMBDA_AM180_ANIMS} (non-akimbo branch). */
    private static BusAnimation am180(String type) {
        return switch (type) {
            case EQUIP -> new BusAnimation().addBus("EQUIP", new BusAnimationSequence()
                    .addPos(45, 0, 0, 0).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL));
            case CYCLE -> AM180.get("Fire");
            case CYCLE_DRY -> AM180.get("FireDry");
            case RELOAD -> AM180.get("Reload");
            case "JAMMED" -> AM180.get("Jammed");
            case INSPECT -> AM180.get("Inspect");
            default -> null;
        };
    }

    /** {@code XFactory556mm.LAMBDA_STG77_ANIMS} (non-akimbo branch). */
    private static BusAnimation stg77(String type, boolean aiming) {
        return switch (type) {
            case EQUIP -> new BusAnimation().addBus("EQUIP", new BusAnimationSequence()
                    .addPos(45, 0, 0, 0).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL));
            case CYCLE -> new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence()
                            .addPos(0, 0, aiming ? -0.125 : -0.375, 25, BusAnimationKeyframe.IType.SIN_DOWN)
                            .addPos(0, 0, 0, 75, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("SAFETY", new BusAnimationSequence().addPos(0.25, 0, 0, 0)
                            .addPos(0.25, 0, 0, 2000).addPos(0, 0, 0, 50));
            case CYCLE_DRY -> STG77.get("FireDry");
            case RELOAD -> STG77.get("Reload");
            case INSPECT -> STG77.get("Inspect");
            default -> null;
        };
    }

    /** {@code XFactory40mm.LAMBDA_CONGOLAKE_ANIMS}. */
    private static BusAnimation congolake(String type, int magCount) {
        return switch (type) {
            case EQUIP -> CONGOLAKE.get("Equip");
            case CYCLE -> CONGOLAKE.get(magCount <= 1 ? "FireEmpty" : "Fire");
            case RELOAD -> CONGOLAKE.get(magCount == 0 ? "ReloadEmpty" : "ReloadStart");
            case "RELOAD_CYCLE" -> CONGOLAKE.get("Reload");
            case "RELOAD_END" -> CONGOLAKE.get("ReloadEnd");
            case "JAMMED" -> CONGOLAKE.get("Jammed");
            case INSPECT -> CONGOLAKE.get("Inspect");
            default -> null;
        };
    }

    /** {@code XFactoryFlamer.LAMBDA_FLAMER_ANIMS}. */
    private static BusAnimation flamer(String type) {
        return switch (type) {
            case EQUIP -> new BusAnimation().addBus("EQUIP", new BusAnimationSequence()
                    .addPos(-45, 0, 0, 0).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_DOWN));
            case RELOAD -> FLAMETHROWER.get("Reload");
            case INSPECT, "JAMMED" -> new BusAnimation()
                    .addBus("ROTATE", new BusAnimationSequence()
                            .addPos(0, 0, 45, 250, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, 45, 350)
                            .addPos(0, 0, -15, 150, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL));
            default -> null;
        };
    }

    /** {@code XFactory12ga.LAMBDA_LIBERATOR_ANIMS}. */
    private static BusAnimation liberator(String type, int ammo) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(60, 0, 0, 0).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, -2.5, 50, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 350, BusAnimationKeyframe.IType.SIN_FULL));
            case CYCLE_DRY: return new BusAnimation();
            case RELOAD: if(ammo == 0) return new BusAnimation()
                    .addBus("LATCH", new BusAnimationSequence().addPos(15, 0, 0, 100))
                    .addBus("BREAK", new BusAnimationSequence().addPos(0, 0, 0, 100).addPos(60, 0, 0, 350, BusAnimationKeyframe.IType.SIN_DOWN))
                    .addBus("SHELL1", new BusAnimationSequence().addPos(2, -4, -2, 0).addPos(2, -4, -2, 400).addPos(0, 0, -2, 450, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 50, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("SHELL2", new BusAnimationSequence().addPos(2, -4, -2, 0))
                    .addBus("SHELL3", new BusAnimationSequence().addPos(2, -4, -2, 0))
                    .addBus("SHELL4", new BusAnimationSequence().addPos(2, -4, -2, 0));
                if(ammo == 1) return new BusAnimation()
                        .addBus("LATCH", new BusAnimationSequence().addPos(15, 0, 0, 100))
                        .addBus("BREAK", new BusAnimationSequence().addPos(0, 0, 0, 100).addPos(60, 0, 0, 350, BusAnimationKeyframe.IType.SIN_DOWN))
                        .addBus("SHELL1", new BusAnimationSequence().addPos(0, 0, 0, 0))
                        .addBus("SHELL2", new BusAnimationSequence().addPos(2, -4, -2, 0).addPos(2, -4, -2, 400).addPos(0, 0, -2, 450, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 50, BusAnimationKeyframe.IType.SIN_UP))
                        .addBus("SHELL3", new BusAnimationSequence().addPos(2, -4, -2, 0))
                        .addBus("SHELL4", new BusAnimationSequence().addPos(2, -4, -2, 0));
                if(ammo == 2) return new BusAnimation()
                        .addBus("LATCH", new BusAnimationSequence().addPos(15, 0, 0, 100))
                        .addBus("BREAK", new BusAnimationSequence().addPos(0, 0, 0, 100).addPos(60, 0, 0, 350, BusAnimationKeyframe.IType.SIN_DOWN))
                        .addBus("SHELL1", new BusAnimationSequence().addPos(0, 0, 0, 0))
                        .addBus("SHELL2", new BusAnimationSequence().addPos(0, 0, 0, 0))
                        .addBus("SHELL3", new BusAnimationSequence().addPos(2, -4, -2, 0).addPos(2, -4, -2, 400).addPos(0, 0, -2, 450, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 50, BusAnimationKeyframe.IType.SIN_UP))
                        .addBus("SHELL4", new BusAnimationSequence().addPos(2, -4, -2, 0));
                if(ammo == 3) return new BusAnimation()
                        .addBus("LATCH", new BusAnimationSequence().addPos(15, 0, 0, 100))
                        .addBus("BREAK", new BusAnimationSequence().addPos(0, 0, 0, 100).addPos(60, 0, 0, 350, BusAnimationKeyframe.IType.SIN_DOWN))
                        .addBus("SHELL1", new BusAnimationSequence().addPos(0, 0, 0, 0))
                        .addBus("SHELL2", new BusAnimationSequence().addPos(0, 0, 0, 0))
                        .addBus("SHELL3", new BusAnimationSequence().addPos(0, 0, 0, 0))
                        .addBus("SHELL4", new BusAnimationSequence().addPos(2, -4, -2, 0).addPos(2, -4, -2, 400).addPos(0, 0, -2, 450, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 50, BusAnimationKeyframe.IType.SIN_UP));
            case RELOAD_CYCLE:
                if(ammo == 0) return new BusAnimation()
                        .addBus("LATCH", new BusAnimationSequence().addPos(15, 0, 0, 0))
                        .addBus("BREAK", new BusAnimationSequence().addPos(60, 0, 0, 0))
                        .addBus("SHELL1", new BusAnimationSequence().addPos(0, 0, 0, 0))
                        .addBus("SHELL2", new BusAnimationSequence().addPos(2, -4, -2, 0).addPos(0, 0, -2, 450, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 50, BusAnimationKeyframe.IType.SIN_UP))
                        .addBus("SHELL3", new BusAnimationSequence().addPos(2, -4, -2, 0))
                        .addBus("SHELL4", new BusAnimationSequence().addPos(2, -4, -2, 0));
                if(ammo == 1) return new BusAnimation()
                        .addBus("LATCH", new BusAnimationSequence().addPos(15, 0, 0, 0))
                        .addBus("BREAK", new BusAnimationSequence().addPos(60, 0, 0, 0))
                        .addBus("SHELL1", new BusAnimationSequence().addPos(0, 0, 0, 0))
                        .addBus("SHELL2", new BusAnimationSequence().addPos(0, 0, 0, 0))
                        .addBus("SHELL3", new BusAnimationSequence().addPos(2, -4, -2, 0).addPos(0, 0, -2, 450, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 50, BusAnimationKeyframe.IType.SIN_UP))
                        .addBus("SHELL4", new BusAnimationSequence().addPos(2, -4, -2, 0));
                if(ammo == 2) return new BusAnimation()
                        .addBus("LATCH", new BusAnimationSequence().addPos(15, 0, 0, 0))
                        .addBus("BREAK", new BusAnimationSequence().addPos(60, 0, 0, 0))
                        .addBus("SHELL1", new BusAnimationSequence().addPos(0, 0, 0, 0))
                        .addBus("SHELL2", new BusAnimationSequence().addPos(0, 0, 0, 0))
                        .addBus("SHELL3", new BusAnimationSequence().addPos(0, 0, 0, 0))
                        .addBus("SHELL4", new BusAnimationSequence().addPos(2, -4, -2, 0).addPos(0, 0, -2, 450, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 50, BusAnimationKeyframe.IType.SIN_UP));
                return null;
            case RELOAD_END: return new BusAnimation()
                    .addBus("LATCH", new BusAnimationSequence().addPos(15, 0, 0, 0).addPos(15, 0, 0, 250).addPos(0, 0, 0, 50))
                    .addBus("BREAK", new BusAnimationSequence().addPos(60, 0, 0, 0).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus(ammo >= 0 ? "SHELL1" : "NULL", new BusAnimationSequence().addPos(0, 0, 0, 0))
                    .addBus(ammo >= 1 ? "SHELL2" : "NULL", new BusAnimationSequence().addPos(0, 0, 0, 0))
                    .addBus(ammo >= 2 ? "SHELL3" : "NULL", new BusAnimationSequence().addPos(0, 0, 0, 0))
                    .addBus(ammo >= 3 ? "SHELL4" : "NULL", new BusAnimationSequence().addPos(0, 0, 0, 0))
                    .addBus(ammo < 0 ? "SHELL1" : "NULL", new BusAnimationSequence().addPos(2, -8, -2, 0))
                    .addBus(ammo < 1 ? "SHELL2" : "NULL", new BusAnimationSequence().addPos(2, -8, -2, 0))
                    .addBus(ammo < 2 ? "SHELL3" : "NULL", new BusAnimationSequence().addPos(2, -8, -2, 0))
                    .addBus(ammo < 3 ? "SHELL4" : "NULL", new BusAnimationSequence().addPos(2, -8, -2, 0));
            case JAMMED: return new BusAnimation()
                    .addBus("LATCH", new BusAnimationSequence().addPos(15, 0, 0, 0).addPos(15, 0, 0, 250).addPos(0, 0, 0, 50).addPos(0, 0, 0, 550).addPos(15, 0, 0, 100).addPos(15, 0, 0, 600).addPos(0, 0, 0, 50))
                    .addBus("BREAK", new BusAnimationSequence().addPos(60, 0, 0, 0).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, 0, 600).addPos(45, 0, 0, 250, BusAnimationKeyframe.IType.SIN_DOWN).addPos(45, 0, 0, 300).addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus(ammo >= 0 ? "SHELL1" : "NULL", new BusAnimationSequence().addPos(0, 0, 0, 0))
                    .addBus(ammo >= 1 ? "SHELL2" : "NULL", new BusAnimationSequence().addPos(0, 0, 0, 0))
                    .addBus(ammo >= 2 ? "SHELL3" : "NULL", new BusAnimationSequence().addPos(0, 0, 0, 0))
                    .addBus(ammo >= 3 ? "SHELL4" : "NULL", new BusAnimationSequence().addPos(0, 0, 0, 0))
                    .addBus(ammo < 0 ? "SHELL1" : "NULL", new BusAnimationSequence().addPos(2, -8, -2, 0))
                    .addBus(ammo < 1 ? "SHELL2" : "NULL", new BusAnimationSequence().addPos(2, -8, -2, 0))
                    .addBus(ammo < 2 ? "SHELL3" : "NULL", new BusAnimationSequence().addPos(2, -8, -2, 0))
                    .addBus(ammo < 3 ? "SHELL4" : "NULL", new BusAnimationSequence().addPos(2, -8, -2, 0));
            case INSPECT: return new BusAnimation()
                    .addBus("LATCH", new BusAnimationSequence().addPos(15, 0, 0, 100).addPos(15, 0, 0, 1100).addPos(0, 0, 0, 50))
                    .addBus("BREAK", new BusAnimationSequence().addPos(0, 0, 0, 100).addPos(60, 0, 0, 350, BusAnimationKeyframe.IType.SIN_DOWN).addPos(60, 0, 0, 500).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus(ammo > 0 ? "SHELL1" : "NULL", new BusAnimationSequence().addPos(0, 0, 0, 0))
                    .addBus(ammo > 1 ? "SHELL2" : "NULL", new BusAnimationSequence().addPos(0, 0, 0, 0))
                    .addBus(ammo > 2 ? "SHELL3" : "NULL", new BusAnimationSequence().addPos(0, 0, 0, 0))
                    .addBus(ammo > 3 ? "SHELL4" : "NULL", new BusAnimationSequence().addPos(0, 0, 0, 0))
                    .addBus(ammo < 1 ? "SHELL1" : "NULL", new BusAnimationSequence().addPos(2, -8, -2, 0))
                    .addBus(ammo < 2 ? "SHELL2" : "NULL", new BusAnimationSequence().addPos(2, -8, -2, 0))
                    .addBus(ammo < 3 ? "SHELL3" : "NULL", new BusAnimationSequence().addPos(2, -8, -2, 0))
                    .addBus(ammo < 4 ? "SHELL4" : "NULL", new BusAnimationSequence().addPos(2, -8, -2, 0));
            }

            return null;
    }

    /** {@code LAMBDA_SHREDDER_ANIMS}. */
    private static BusAnimation shredder(String type) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(60, 0, 0, 0).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, -1, 50, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("CYCLE", new BusAnimationSequence().addPos(0, 0, 0, 150).addPos(0, 0, 18, 100));
            case CYCLE_DRY: return new BusAnimation()
                    .addBus("CYCLE", new BusAnimationSequence().addPos(0, 0, 0, 150).addPos(0, 0, 18, 100));
            case RELOAD: return new BusAnimation()
                    .addBus("MAG", new BusAnimationSequence().addPos(0, -8, 0, 250, BusAnimationKeyframe.IType.SIN_UP).addPos(0, -8, 0, 1000).addPos(0, 0, 0, 300))
                    .addBus("LIFT", new BusAnimationSequence().addPos(0, 0, 0, 750).addPos(-25, 0, 0, 300, BusAnimationKeyframe.IType.SIN_FULL).addPos(-25, 0, 0, 500).addPos(-27, 0, 0, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(-25, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL).addPos(-25, 0, 0, 150).addPos(0, 0, 0, 300, BusAnimationKeyframe.IType.SIN_FULL));
            case JAMMED: return new BusAnimation()
                    .addBus("MAG", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(0, -2, 0, 150, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, 0, 100))
                    .addBus("LIFT", new BusAnimationSequence().addPos(0, 0, 0, 750).addPos(-2, 0, 0, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL));
            case INSPECT: return new BusAnimation()
                    .addBus("MAG", new BusAnimationSequence()
                            .addPos(0, -1, 0, 150).addPos(6, -1, 0, 150).addPos(6, 12, 0, 350, BusAnimationKeyframe.IType.SIN_DOWN).addPos(6, -2, 0, 350, BusAnimationKeyframe.IType.SIN_UP).addPos(6, -1, 0, 50)
                            .addPos(6, -1, 0, 100).addPos(0, -1, 0, 150, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("SPEEN", new BusAnimationSequence().addPos(0, 0, 0, 300).addPos(360, 0, 0, 700))
                    .addBus("LIFT", new BusAnimationSequence().addPos(0, 0, 0, 1450).addPos(-2, 0, 0, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL));
            }

            return null;
    }

    /** {@code LAMBDA_SEXY_ANIMS}. */
    private static BusAnimation sexy(String type, int ammo) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(45, 0, 0, 0).addPos(0, 0, 0, 1000, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE:
                int amount = ammo;
                return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().hold(50).addPos(0, 0, -0.25, 50, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("BARREL", new BusAnimationSequence().addPos(0, 0, -1, 50, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 150))
                    .addBus("CYCLE", new BusAnimationSequence().addPos(1, 0, 0, 150))
                    .addBus("HOOD", new BusAnimationSequence().hold(50).addPos(3, 0, 0, 50, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 50, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("SHELLS", new BusAnimationSequence().setPos(amount - 1, 0, 0));
            case CYCLE_DRY: return new BusAnimation()
                    .addBus("CYCLE", new BusAnimationSequence().addPos(0, 0, 18, 50));
            case RELOAD: return new BusAnimation()
                    .addBus("LOWER", new BusAnimationSequence().addPos(15, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).hold(2750).addPos(12, 0, 0, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(15, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL).hold(1050).addPos(18, 0, 0, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(15, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL).hold(300).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("LEVER", new BusAnimationSequence().addPos(0, 0, 1, 150).hold(4700).addPos(0, 0, 0, 150))
                    .addBus("HOOD", new BusAnimationSequence().hold(250).addPos(60, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).hold(3250).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("BELT", new BusAnimationSequence().setPos(1, 0, 0).hold(750).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_UP).hold(2000).addPos(1, 0, 0, 500, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("MAG", new BusAnimationSequence().hold(1500).addPos(0, -1, 0, 250, BusAnimationKeyframe.IType.SIN_UP).addPos(2, -1, 0, 500, BusAnimationKeyframe.IType.SIN_UP).addPos(7, 1, 0, 250, BusAnimationKeyframe.IType.SIN_UP).addPos(15, 2, 0, 250).setPos(0, -2, 0).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("MAGROT", new BusAnimationSequence().hold(2250).addPos(0, 0, -180, 500, BusAnimationKeyframe.IType.SIN_FULL).setPos(0, 0, 0));
            case INSPECT: return new BusAnimation()
                    .addBus("BOTTLE", new BusAnimationSequence().setPos(8, -8, -2).addPos(6, -4, -2, 500, BusAnimationKeyframe.IType.SIN_DOWN).addPos(3, -3, -5, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(3, -2, -5, 1000).addPos(4, -6, -2, 750, BusAnimationKeyframe.IType.SIN_FULL).addPos(6, -8, -2, 500, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("SIP", new BusAnimationSequence().setPos(25, 0, 0).hold(500).addPos(-90, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(-110, 0, 0, 1000).addPos(25, 0, 0, 750, BusAnimationKeyframe.IType.SIN_FULL));
            }

            return null;
    }

    /** {@code LAMBDA_MARESLEG_ANIMS}. */
    private static BusAnimation maresleg(String type, int ammo) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(-60, 0, 0, 0).addPos(0, 0, -3, 500, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, 0, 50).addPos(0, 0, -1, 50).addPos(0, 0, 0, 250))
                    .addBus("SIGHT", new BusAnimationSequence().addPos(35, 0, 0, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("LEVER", new BusAnimationSequence().addPos(0, 0, 0, 600).addPos(-85, 0, 0, 200).addPos(0, 0, 0, 200))
                    .addBus("TURN", new BusAnimationSequence().addPos(0, 0, 0, 600).addPos(0, 0, 45, 200, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("HAMMER", new BusAnimationSequence().addPos(30, 0, 0, 50).addPos(30, 0, 0, 550).addPos(0, 0, 0, 200));
            case CYCLE_DRY: return new BusAnimation()
                    .addBus("LEVER", new BusAnimationSequence().addPos(0, 0, 0, 600).addPos(-90, 0, 0, 200).addPos(0, 0, 0, 200))
                    .addBus("TURN", new BusAnimationSequence().addPos(0, 0, 0, 600).addPos(0, 0, 45, 200, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("HAMMER", new BusAnimationSequence().addPos(30, 0, 0, 50).addPos(30, 0, 0, 550).addPos(0, 0, 0, 200));
            case RELOAD:
                boolean empty = ammo <= 0;
                return new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().addPos(30, 0, 0, 400, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("LEVER", new BusAnimationSequence().addPos(0, 0, 0, 400).addPos(-85, 0, 0, 200))
                    .addBus("SHELL", new BusAnimationSequence().addPos(0, 0, 0, 600).addPos(0, 0.25, -3, 0).addPos(0, empty ? 0.25 : 0.125, -1.5, 150, BusAnimationKeyframe.IType.SIN_UP).addPos(0, empty ? 0.25 : -0.25, 0, 150, BusAnimationKeyframe.IType.SIN_DOWN))
                    .addBus("FLAG", new BusAnimationSequence().addPos(0, 0, 0, empty ? 900 : 0).addPos(1, 1, 1, 0));
            case RELOAD_CYCLE: return new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().addPos(30, 0, 0, 0))
                    .addBus("LEVER", new BusAnimationSequence().addPos(-85, 0, 0, 0))
                    .addBus("SHELL", new BusAnimationSequence().addPos(0, 0.25, -3, 0).addPos(0, 0.125, -1.5, 150, BusAnimationKeyframe.IType.SIN_UP).addPos(0, -0.125, 0, 150, BusAnimationKeyframe.IType.SIN_DOWN))
                    .addBus("FLAG", new BusAnimationSequence().addPos(1, 1, 1, 0));
            case RELOAD_END: return new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().addPos(30, 0, 0, 0).addPos(30, 0, 0, 250).addPos(0, 0, 0, 400, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("LEVER", new BusAnimationSequence().addPos(-85, 0, 0, 0).addPos(0, 0, 0, 200))
                    .addBus("FLAG", new BusAnimationSequence().addPos(1, 1, 1, 0));
            case JAMMED: return new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().addPos(30, 0, 0, 0).addPos(30, 0, 0, 250).addPos(0, 0, 0, 400, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("LEVER", new BusAnimationSequence().addPos(-85, 0, 0, 0).addPos(-15, 0, 0, 200).addPos(-15, 0, 0, 650).addPos(-85, 0, 0, 200).addPos(-15, 0, 0, 200).addPos(-15, 0, 0, 200).addPos(-85, 0, 0, 200).addPos(0, 0, 0, 200))
                    .addBus("TURN", new BusAnimationSequence().addPos(0, 0, 0, 850).addPos(0, 0, 45, 200, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 45, 800).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("FLAG", new BusAnimationSequence().addPos(1, 1, 1, 0));
            case INSPECT: return new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().addPos(-35, 0, 0, 300, BusAnimationKeyframe.IType.SIN_FULL).addPos(-35, 0, 0, 1150).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("TURN", new BusAnimationSequence().addPos(0, 0, 0, 450).addPos(0, 0, -90, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, -90, 500).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL));
            }

            return null;
    }

    /** {@code LAMBDA_MARESLEG_SHORT_ANIMS}. */
    private static BusAnimation mareslegShort(String type, int ammo) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(-60, 0, 0, 0).addPos(0, 0, -3, 250, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, 0, 50).addPos(0, 0, -1, 50).addPos(0, 0, 0, 250))
                    .addBus("SIGHT", new BusAnimationSequence().addPos(35, 0, 0, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("LEVER", new BusAnimationSequence().addPos(0, 0, 0, 600).addPos(-85, 0, 0, 200).addPos(0, 0, 0, 200))
                    .addBus("HAMMER", new BusAnimationSequence().addPos(30, 0, 0, 50).addPos(30, 0, 0, 550).addPos(0, 0, 0, 200))
                    .addBus("FLIP", new BusAnimationSequence().addPos(0, 0, 0, 600).addPos(360, 0, 0, 400))
                    .addBus("SHELL", new BusAnimationSequence().addPos(-20, 0, 0, 0)); //gets rid of the shell in the barrel during cycling
            case CYCLE_DRY: return new BusAnimation()
                    .addBus("LEVER", new BusAnimationSequence().addPos(0, 0, 0, 600).addPos(-90, 0, 0, 200).addPos(0, 0, 0, 200))
                    .addBus("HAMMER", new BusAnimationSequence().addPos(30, 0, 0, 50).addPos(30, 0, 0, 550).addPos(0, 0, 0, 200))
                    .addBus("FLIP", new BusAnimationSequence().addPos(0, 0, 0, 600).addPos(360, 0, 0, 400))
                    .addBus("SHELL", new BusAnimationSequence().addPos(-20, 0, 0, 0));
            case JAMMED: return new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().addPos(30, 0, 0, 0).addPos(30, 0, 0, 250).addPos(0, 0, 0, 400, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("LEVER", new BusAnimationSequence().addPos(-85, 0, 0, 0).addPos(-15, 0, 0, 200).addPos(-15, 0, 0, 650).addPos(-85, 0, 0, 200).addPos(-15, 0, 0, 200).addPos(-15, 0, 0, 200).addPos(-85, 0, 0, 200).addPos(0, 0, 0, 200))
                    .addBus("FLAG", new BusAnimationSequence().addPos(1, 1, 1, 0));
            }

            return maresleg(type, ammo);
    }

    /** {@code LAMBDA_STAR_F_ANIMS}. */
    private static BusAnimation starF(String type, int ammo, boolean aiming) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(45, 0, 0, 0).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, 0, 50).addPos(0, 0, aiming ? -0.125 : -0.5, 15, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 35, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("SLIDE", new BusAnimationSequence().addPos(0, 0, 0, 50).addPos(0, 0, aiming ? -0.5 : -1, 25, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 75, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("HAMMER", new BusAnimationSequence().addPos(1, 0, 0, 50, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, 0, 50, BusAnimationKeyframe.IType.SIN_DOWN))
                    .addBus("BULLET", ammo <= 1 ? new BusAnimationSequence().setPos(100, 0, 0) : new BusAnimationSequence().addPos(0, 0, 0, 90).addPos(0, 0.5, 2.25, 50));
            case CYCLE_DRY: return new BusAnimation()
                    .addBus("HAMMER", new BusAnimationSequence().addPos(1, 0, 0, 50, BusAnimationKeyframe.IType.SIN_UP).hold(450).addPos(0, 0, 0, 50, BusAnimationKeyframe.IType.SIN_DOWN))
                    .addBus("SLIDE", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(0, 0, aiming ? -0.5 : -1, 100, BusAnimationKeyframe.IType.SIN_FULL).hold(100).addPos(0, 0, 0, 75, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("EQUIP", new BusAnimationSequence().addPos(0, 0, 0, 600).addPos(-3, 0, 0, 175, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("BULLET", new BusAnimationSequence().setPos(100, 0, 0));
            case RELOAD:
                return new BusAnimation()
                        .addBus("TILT", new BusAnimationSequence().addPos(-30, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL).hold(1500).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL))
                        .addBus("SLIDE", new BusAnimationSequence().addPos(0, 0, 0, 250).addPos(0, 0, -1, 100, BusAnimationKeyframe.IType.SIN_FULL).hold(1125).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_UP))
                        .addBus("MAG", new BusAnimationSequence().addPos(0, 0, 0, 250).addPos(0, -7, -1.5, 300, BusAnimationKeyframe.IType.SIN_UP).hold(400).addPos(0, 0, 0, 300, BusAnimationKeyframe.IType.SIN_UP))
                        .addBus("EQUIP", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(3, 0, 0, 750, BusAnimationKeyframe.IType.SIN_FULL).addPos(-3, 0, 0, 50, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL))
                        .addBus("TURN", new BusAnimationSequence().addPos(0, 0, 0, 200).addPos(0, 0, 15, 300, BusAnimationKeyframe.IType.SIN_FULL).hold(900).addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_FULL))
                        .addBus("BULLET", new BusAnimationSequence().setPos(ammo <= 1 ? 100 : 0, 0, 0).hold(750).setPos(0, 0, 0).hold(750).addPos(0, 0.5, 2.25, 50));
            case JAMMED: return new BusAnimation()
                    .addBus("TILT", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(-30, 0, 0, 150, BusAnimationKeyframe.IType.SIN_FULL).hold(800).addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("TURN", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(0, 0, 25, 150, BusAnimationKeyframe.IType.SIN_FULL).hold(800).addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("SLIDE", new BusAnimationSequence().addPos(0, 0, 0, 750).addPos(0, 0, -0.5, 100, BusAnimationKeyframe.IType.SIN_FULL).hold(100).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_UP).hold(100).addPos(0, 0, -0.5, 100, BusAnimationKeyframe.IType.SIN_FULL).hold(100).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("BULLET", new BusAnimationSequence().setPos(0, 0.5, 2.25).hold(750).addPos(0, 0.5, 1.25, 100, BusAnimationKeyframe.IType.SIN_FULL).hold(100).addPos(0, 0.5, 2.25, 100, BusAnimationKeyframe.IType.SIN_UP).hold(100).addPos(0, 0.5, 1.25, 100, BusAnimationKeyframe.IType.SIN_FULL).hold(100).addPos(0, 0.5, 2.25, 100, BusAnimationKeyframe.IType.SIN_UP));
            case INSPECT: return new BusAnimation()
                    .addBus("TILT", new BusAnimationSequence().addPos(-30, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL).hold(1500).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("TURN", new BusAnimationSequence().addPos(0, 0, 25, 250, BusAnimationKeyframe.IType.SIN_FULL).hold(1500).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("SLIDE", new BusAnimationSequence().addPos(0, 0, 0, 350).addPos(0, 0, -0.5, 100, BusAnimationKeyframe.IType.SIN_FULL).hold(1125).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("BULLET", ammo <= 1 ? new BusAnimationSequence().setPos(100, 0, 0) : new BusAnimationSequence().setPos(0, 0.5, 2.25).hold(350).addPos(0, 0.5, 1.25, 100, BusAnimationKeyframe.IType.SIN_FULL).hold(1125).addPos(0, 0.5, 2.25, 100, BusAnimationKeyframe.IType.SIN_UP));
            }

            return null;
    }

    /** {@code LAMBDA_DOUBLE_BARREL_ANIMS}. */
    private static BusAnimation doubleBarrel(String type) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(-60, 0, 0, 0).addPos(0, 0, -3, 500, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, -1, 50).addPos(0, 0, 0, 250))
                    .addBus("BUCKLE", new BusAnimationSequence().addPos(0, -60, 0, 50).addPos(0, 0, 0, 250));
            case RELOAD: return new BusAnimation()
                    .addBus("TURN", new BusAnimationSequence()
                            .addPos(0, 30, 0, 350, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 30, 0, 1150)
                            .addPos(0, 0, 0, 350, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("LEVER", new BusAnimationSequence()
                            .addPos(0, 0, 0, 250)
                            .addPos(0, 0, -90, 100, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, -90, 1300)
                            .addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("BARREL", new BusAnimationSequence()
                            .addPos(0, 0, 0, 300)
                            .addPos(60, 0, 0, 150, BusAnimationKeyframe.IType.SIN_UP)
                            .addPos(60, 0, 0, 1150)
                            .addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("LIFT", new BusAnimationSequence()
                            .addPos(0, 0, 0, 350)
                            .addPos(-5, 0, 0, 150, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, 0, 700)
                            .addPos(-5, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_UP) //1500
                            .addPos(45, 0, 0, 150)
                            .addPos(45, 0, 0, 150)
                            .addPos(-5, 0, 0, 150, BusAnimationKeyframe.IType.SIN_DOWN)
                            .addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL)) //2050
                    .addBus("SHELLS", new BusAnimationSequence()
                            .addPos(0, 0, 0, 450)
                            .addPos(0, 0, -2.5, 100)
                            .addPos(0, -5, -5, 350, BusAnimationKeyframe.IType.SIN_DOWN)
                            .addPos(0, -3, -2, 0)
                            .addPos(0, 0, -2, 250)
                            .addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_UP)) //1300
                    .addBus("SHELL_FLIP", new BusAnimationSequence().addPos(0, 0, 0, 450).addPos(-360, 0, 0, 450).addPos(0, 0, 0, 0));
            case INSPECT: return new BusAnimation()
                    .addBus("LEVER", new BusAnimationSequence()
                            .addPos(0, 0, 0, 250)
                            .addPos(0, 0, -90, 100, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, -90, 800)
                            .addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("BARREL", new BusAnimationSequence()
                            .addPos(0, 0, 0, 300)
                            .addPos(60, 0, 0, 150, BusAnimationKeyframe.IType.SIN_UP)
                            .addPos(60, 0, 0, 650)
                            .addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("LIFT", new BusAnimationSequence()
                            .addPos(0, 0, 0, 350)
                            .addPos(-5, 0, 0, 150, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, 0, 200)
                            .addPos(-5, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL)
                            .addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_UP) //1500
                            .addPos(45, 0, 0, 150)
                            .addPos(45, 0, 0, 150)
                            .addPos(-5, 0, 0, 150, BusAnimationKeyframe.IType.SIN_DOWN)
                            .addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL));
            }

            return null;
    }

    /** {@code LAMBDA_CARBINE_ANIMS}. */
    private static BusAnimation carbine(String type, int ammo, boolean aiming) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(45, 0, 0, 0).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL));
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, aiming ? -0.25 : -0.5, 50, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("SLIDE", new BusAnimationSequence().addPos(0, 0, -1, 50, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus(ammo <= 1 ? "NULL" : "REL", new BusAnimationSequence().addPos(0, 0, 0.25, 50).addPos(0, 0.125, 1.25, 100, BusAnimationKeyframe.IType.SIN_UP));
            case CYCLE_DRY: return new BusAnimation()
                    .addBus("SLIDE", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(0, 0, -1, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, -1, 50).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_UP));
            case RELOAD: return new BusAnimation()
                    .addBus("MAG", new BusAnimationSequence().addPos(0, -4, 0, 250, BusAnimationKeyframe.IType.SIN_UP).addPos(0, -4, 0, 750).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_DOWN))
                    .addBus("LIFT", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(-25, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL).addPos(-25, 0, 0, 1000))
                    .addBus("BULLET", new BusAnimationSequence().addPos(ammo == 0 ? 1 : 0, 0, 0, 0).addPos(0, 0, 0, 1000));
            case RELOAD_END: return new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().addPos(-25, 0, 0, 0).addPos(-25, 0, 0, 750).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("SLIDE", new BusAnimationSequence().addPos(0, 0, 0, 250).addPos(0, 0, -1, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, -1, 50).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("REL", new BusAnimationSequence().addPos(0, 0, 0, 250).addPos(0, 0, 0.25, 150).addPos(0, 0.125, 1.25, 100, BusAnimationKeyframe.IType.SIN_UP));
            case JAMMED: return new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().addPos(-25, 0, 0, 0).addPos(-25, 0, 0, 750).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 250).addPos(-25, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL).addPos(-25, 0, 0, 750).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("SLIDE", new BusAnimationSequence().addPos(0, 0, 0, 250).addPos(0, 0, -1, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, -1, 50).addPos(0, 0, -0.25, 100, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, -0.25, 1250).addPos(0, 0, -1, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, -1, 50).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("REL", new BusAnimationSequence().addPos(0, 0, 0, 250).addPos(0, 0, 0.25, 150).addPos(0, 0.125, 1, 100, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0.125, 1, 1250).addPos(0, 0.125, 0.25, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0.125, 1, 100, BusAnimationKeyframe.IType.SIN_UP));
            case INSPECT: return new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().addPos(-25, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL).addPos(-25, 0, 0, 1500).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("SLIDE", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(0, 0, -0.75, 150, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, -0.75, 1000).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus(ammo == 0 ? "NULL" : "REL", new BusAnimationSequence().addPos(0, 0.125, 1.25, 0).addPos(0, 0.125, 1.25, 500).addPos(0, 0.125, 0.5, 150, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0.125, 0.5, 1000).addPos(0, 0.125, 1.25, 100, BusAnimationKeyframe.IType.SIN_UP));
            }

            return null;
    }

    /** {@code LAMBDA_HENRY_ANIMS}. */
    private static BusAnimation henry(String type, int ammo) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(-90, 0, 0, 0).addPos(0, 0, -3, 350, BusAnimationKeyframe.IType.SIN_DOWN))
                    .addBus("SIGHT", new BusAnimationSequence().addPos(80, 0, 0, 0).addPos(80, 0, 0, 500).addPos(0, 0, -3, 250, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, 0, 50).addPos(0, 0, -1, 50).addPos(0, 0, 0, 250))
                    .addBus("SIGHT", new BusAnimationSequence().addPos(35, 0, 0, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("LEVER", new BusAnimationSequence().addPos(0, 0, 0, 600).addPos(-90, 0, 0, 200).addPos(0, 0, 0, 200))
                    .addBus("TURN", new BusAnimationSequence().addPos(0, 0, 0, 600).addPos(0, 0, 45, 200, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("HAMMER", new BusAnimationSequence().addPos(30, 0, 0, 50).addPos(30, 0, 0, 550).addPos(0, 0, 0, 200));
            case CYCLE_DRY: return new BusAnimation()
                    .addBus("LEVER", new BusAnimationSequence().addPos(0, 0, 0, 600).addPos(-90, 0, 0, 200).addPos(0, 0, 0, 200))
                    .addBus("TURN", new BusAnimationSequence().addPos(0, 0, 0, 600).addPos(0, 0, 45, 200, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("HAMMER", new BusAnimationSequence().addPos(30, 0, 0, 50).addPos(30, 0, 0, 550).addPos(0, 0, 0, 200));
            case RELOAD: return new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().addPos(-60, 0, 0, 400, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("TWIST", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(0, 0, -90, 200, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("BULLET", new BusAnimationSequence().addPos(0, 0, 0, 700).addPos(3, 0, -6, 0).addPos(0, 0, 1, 300, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL));
            case RELOAD_CYCLE: return new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().addPos(-60, 0, 0, 0))
                    .addBus("TWIST", new BusAnimationSequence().addPos(0, 0, -90, 0))
                    .addBus("BULLET", new BusAnimationSequence().addPos(3, 0, -6, 0).addPos(0, 0, 1, 300, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL));
            case RELOAD_END:
                boolean empty = ammo <= 0;
                return new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().addPos(-60, 0, 0, 0).addPos(-60, 0, 0, 300).addPos(0, 0, 0, 400, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("TWIST", new BusAnimationSequence().addPos(0, 0, -90, 0).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("LEVER", new BusAnimationSequence().addPos(0, 0, 0, 700).addPos(empty ? -90 : 0, 0, 0, 200).addPos(0, 0, 0, 200))
                    .addBus("TURN", new BusAnimationSequence().addPos(0, 0, 0, 700).addPos(0, 0, empty ? 45 : 0, 200, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.SIN_UP));
            case JAMMED: return new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().addPos(-60, 0, 0, 0).addPos(-60, 0, 0, 300).addPos(0, 0, 0, 400, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("TWIST", new BusAnimationSequence().addPos(0, 0, -90, 0).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("LEVER", new BusAnimationSequence().addPos(0, 0, 0, 700).addPos(-90, 0, 0, 200).addPos(0, 0, 0, 200).addPos(0, 0, 0, 500).addPos(-90, 0, 0, 200).addPos(0, 0, 0, 200).addPos(0, 0, 0, 200).addPos(-90, 0, 0, 200).addPos(0, 0, 0, 200))
                    .addBus("TURN", new BusAnimationSequence().addPos(0, 0, 0, 700).addPos(0, 0, 45, 200, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, 0, 500).addPos(0, 0, 45, 200, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 45, 600).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.SIN_FULL));
            case INSPECT: return new BusAnimation()
                    .addBus("YEET", new BusAnimationSequence().addPos(0, 2, 0, 200, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("ROLL", new BusAnimationSequence().addPos(0, 0, 360, 400));
            }

            return null;
    }

    /** {@code LAMBDA_G3_ANIMS}. */
    private static BusAnimation g3(String type, int ammo, boolean aiming) {
            boolean empty = ammo <= 0;
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(45, 0, 0, 0).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL));
            case CYCLE: return new BusAnimation()
                    .addBus("BOLT", new BusAnimationSequence().addPos(0, 0, 0, 20).addPos(0, 0, -4.5, 40).addPos(0, 0, 0, 40))
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, (aiming || !false) ? -0.25 : -0.75, 25, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 75, BusAnimationKeyframe.IType.SIN_FULL));
            case CYCLE_DRY: return new BusAnimation()
                    .addBus("BOLT", new BusAnimationSequence().addPos(0, 0, 0, 250).addPos(0, 0, -0.3125, 100).hold(25).addPos(0, 0, -2.75, 130).hold(50).addPos(0, 0, -2.4375, 50).addPos(0, 0, 0, 85))
                    .addBus("PLUG", new BusAnimationSequence().addPos(0, 0, 0, 250).hold(125).addPos(0, 0, -2.4375, 130).hold(100).addPos(0, 0, 0, 85))
                    .addBus("HANDLE", new BusAnimationSequence().addPos(0, 0, 0, 250).addPos(0, 90, 0, 100).hold(25).hold(180).addPos(0, 0, 0, 50))
                    .addBus("LIFT", new BusAnimationSequence().addPos(0, 0, 0, 400).addPos(-1, 0, 0, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL));
            case RELOAD:
                return new BusAnimation()
                    .addBus("MAG", new BusAnimationSequence()
                            .addPos(0, -8, 0, 250, BusAnimationKeyframe.IType.SIN_UP)    //250
                            .addPos(0, -8, 0, 1050)                    //1300
                            .addPos(0, 0, 0, 250))                    //1550
                    .addBus("BOLT", new BusAnimationSequence()
                            .addPos(0, 0, 0, 200)                    //200
                            .addPos(0, 0, -0.3125, 100)                //300
                            .hold(10)                                //310
                            .addPos(0, 0, -3.25, 200)                //510
                            .holdUntil(1875)                        //1875
                            .addPos(0, 0, -2.9375, 50)                //1925
                            .addPos(0, 0, 0, 100))                    //2025
                    .addBus("PLUG", new BusAnimationSequence()
                            .addPos(0, 0, 0, 310)                    //310
                            .addPos(0, 0, -2.9375, 200)                //510
                            .holdUntil(1925)                        //1925
                            .addPos(0, 0, 0, 100))                    //2025
                    .addBus("HANDLE", new BusAnimationSequence()
                            .addPos(0, 0, 0, 200)                    //200
                            .addPos(0, 90, 0, 100)                    //300
                            .hold(210)                                //510
                            .addPos(0, 90, 45, 75)                    //685
                            .holdUntil(1775)                        //1775
                            .addPos(0, 90, 0, 100)                    //1875
                            .addPos(0, 0, 0, 50))                    //1925
                    .addBus("LIFT", new BusAnimationSequence()
                            .addPos(0, 0, 0, 750)                    //750
                            .addPos(-25, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL)    //1250
                            .holdUntil(1550)                        //1550
                            .addPos(-26, 0, 0, 100, BusAnimationKeyframe.IType.SIN_DOWN)    //1650
                            .addPos(-25, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL)    //1750
                            .holdUntil(2000)                        //2000
                            .addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))    //3500
                    .addBus("BULLET", new BusAnimationSequence().addPos(empty ? 1 : 0, 0, 0, 0).addPos(0, 0, 0, 1000));
            case INSPECT: return new BusAnimation()
                    .addBus("MAG", new BusAnimationSequence()
                            .addPos(0, -1, 0, 150)                    //150
                            .addPos(2, -1, 0, 150)                    //300
                            .addPos(2, 8, 0, 350, BusAnimationKeyframe.IType.SIN_DOWN)    //650
                            .addPos(2, -2, 0, 350, BusAnimationKeyframe.IType.SIN_UP)    //1000
                            .addPos(2, -1, 0, 50)                    //1050
                            .addPos(2, -1, 0, 100)                    //1150
                            .addPos(0, -1, 0, 150, BusAnimationKeyframe.IType.SIN_FULL)    //1300
                            .addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_UP))    //1450
                    .addBus("SPEEN", new BusAnimationSequence().addPos(0, 0, 0, 300).addPos(0, 360, 360, 700))
                    .addBus("LIFT", new BusAnimationSequence().addPos(0, 0, 0, 1450).addPos(-2, 0, 0, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("BULLET", new BusAnimationSequence().addPos(empty ? 1 : 0, 0, 0, 0));
            case JAMMED: return new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(-25, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL).addPos(-25, 0, 0, 1250).addPos(0, 0, 0, 350, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("BOLT", new BusAnimationSequence().addPos(0, 0, 0, 1000).addPos(0, 0, -3.25, 150).addPos(0, 0, 0, 100).addPos(0, 0, 0, 250).addPos(0, 0, -3.25, 150).addPos(0, 0, 0, 100))
                    .addBus("PLUG", new BusAnimationSequence().addPos(0, 0, 0, 1000).addPos(0, 0, -3.25, 150).addPos(0, 0, 0, 100).addPos(0, 0, 0, 250).addPos(0, 0, -3.25, 150).addPos(0, 0, 0, 100));
            }

            return null;
    }

    /** {@code LAMBDA_HANGMAN_ANIMS}. */
    private static BusAnimation hangman(String type) {
            switch(type) {
            case EQUIP: return new BusAnimation().addBus("EQUIP", new BusAnimationSequence().addPos(60, 0, 0, 0).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, 0, 50).addPos(0, 0, -3, 50).addPos(0, 0, 0, 250));
            case RELOAD: return new BusAnimation()
                    .addBus("LID", new BusAnimationSequence().addPos(0, 0, -90, 250).addPos(0, 0, -90, 1500).addPos(0, 0, 0, 250))
                    .addBus("MAG", new BusAnimationSequence().addPos(0, 0, 0, 250).addPos(0, -10, 0, 250, BusAnimationKeyframe.IType.SIN_UP).addPos(0, -10, 0, 500).addPos(0, 0, 0, 350, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("BULLETS", new BusAnimationSequence().addPos(1, 1, 1, 0).addPos(0, 0, 0, 500))
                    .addBus("EQUIP", new BusAnimationSequence().addPos(-15, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(-15, 0, 0, 850).addPos(-25, 0, 0, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 350, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("ROLL", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(0, 0, 25, 250, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 25, 1000).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL));
            case INSPECT: return new BusAnimation()
                    .addBus("TURN", new BusAnimationSequence().addPos(0, 170, 0, 500, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 170, 0, 550).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("ROLL", new BusAnimationSequence().addPos(0, 0, 110, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 110, 550).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("SMACK", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(0, 0, 1, 150, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, -3, 150, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, 0, 350, BusAnimationKeyframe.IType.SIN_FULL));
            case JAMMED: return new BusAnimation()
                    .addBus("LID", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(0, 0, -90, 250).addPos(0, 0, -90, 300).addPos(0, 0, 0, 250))
                    .addBus("MAG", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(0, 0, 0, 250).addPos(0, -3, 0, 150, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("EQUIP", new BusAnimationSequence().addPos(0, 0, 0, 1000).addPos(-10, 0, 0, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 350, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("ROLL", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(0, 0, 25, 250, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 25, 300).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL));
            }

            return null;
    }

    /** {@code LAMBDA_PEPPERBOX_ANIMS}. */
    private static BusAnimation pepperbox(String type) {
            switch(type) {
            case CYCLE: return new BusAnimation()
                    .addBus("ROTATE", new BusAnimationSequence().addPos(0, 0, 0, 1025).addPos(60, 0, 0, 250))
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, 0, 50).addPos(45, 0, 0, 150, BusAnimationKeyframe.IType.SIN_DOWN).addPos(45, 0, 0, 50).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("HAMMER", new BusAnimationSequence().addPos(80, 0, 0, 25).addPos(80, 0, 0, 1000).addPos(0, 0, 0, 250))
                    .addBus("TRIGGER", new BusAnimationSequence().addPos(1, 0, 0, 25).addPos(1, 0, 0, 250).addPos(0, 0, 0, 100));
            case CYCLE_DRY: return new BusAnimation()
                    .addBus("ROTATE", new BusAnimationSequence().addPos(0, 0, 0, 525).addPos(60, 0, 0, 250))
                    .addBus("HAMMER", new BusAnimationSequence().addPos(80, 0, 0, 25).addPos(80, 0, 0, 500).addPos(0, 0, 0, 250))
                    .addBus("TRIGGER", new BusAnimationSequence().addPos(1, 0, 0, 25).addPos(1, 0, 0, 250).addPos(0, 0, 0, 100));
            case EQUIP: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(-45, 0, 0, 0).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.SIN_DOWN));
            case RELOAD: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(90, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(90, 0, 0, 1600).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(-5, 0, 0, 200, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.SIN_DOWN))
                    .addBus("TRANSLATE", new BusAnimationSequence().addPos(0, -12, 5, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, -12, 5, 700).addPos(0, -13, 5, 200).addPos(0, -12, 5, 200).addPos(0, -12, 5, 500).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("LOADER", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(0, 5, -5, 0).addPos(0, 0, -0.1, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, -1, 200).addPos(0, 0, -1, 200).addPos(0, 0, -0.1, 200).addPos(0, 5, -5, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 0))
                    .addBus("ROTATE", new BusAnimationSequence().addPos(0, 0, 0, 2600).addPos(-360 * 1, 0, 0, 750, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("SHOT", new BusAnimationSequence().addPos(1, 0, 0, 1400).addPos(0, 0, 0, 0));
            case INSPECT: return new BusAnimation()
                    .addBus("ROTATE", new BusAnimationSequence().addPos(-360 * 1, 0, 0, 750, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("RECOIL", new BusAnimationSequence().addPos(-5, 0, 0, 200, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.SIN_DOWN));
            case JAMMED: return new BusAnimation()
                    .addBus("ROTATE", new BusAnimationSequence().addPos(0, 0, 0, 1300).addPos(60, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(60, 0, 0, 400).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("TRANSLATE", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(0, -6, 0, 400, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, -6, 0, 2000).addPos(0, 0, 0, 400, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(45, 0, 0, 400, BusAnimationKeyframe.IType.SIN_FULL).addPos(45, 0, 0, 2000).addPos(0, 0, 0, 400, BusAnimationKeyframe.IType.SIN_FULL));
            }

            return null;
    }

    /** {@code LAMBDA_NOPIP_ANIMS}. */
    private static BusAnimation nopip(String type) {
            switch(type) {
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, 0, 50).addPos(0, 0, -3, 50).addPos(0, 0, 0, 250))
                    .addBus("HAMMER", new BusAnimationSequence().addPos(0, 0, 1, 50).addPos(0, 0, 1, 400).addPos(0, 0, 0, 200))
                    .addBus("DRUM", new BusAnimationSequence().addPos(0, 0, 0, 450).addPos(0, 0, 1, 200));
            case CYCLE_DRY: return new BusAnimation()
                    .addBus("HAMMER", new BusAnimationSequence().addPos(0, 0, 1, 50).addPos(0, 0, 1, 300 + 100).addPos(0, 0, 0, 200))
                    .addBus("DRUM", new BusAnimationSequence().addPos(0, 0, 0, 450).addPos(0, 0, 1, 200));
            case EQUIP: return new BusAnimation().addBus("ROTATE", new BusAnimationSequence().addPos(90, 0, 0, 0).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_DOWN));
            case RELOAD: return new BusAnimation()
                        .addBus("RELAOD_TILT", new BusAnimationSequence().addPos(-15, 0, 0, 100).addPos(65, 0, 0, 100).addPos(45, 0, 0, 50).addPos(0, 0, 0, 200).addPos(0, 0, 0, 1450).addPos(-80, 0, 0, 100).addPos(-80, 0, 0, 100).addPos(0, 0, 0, 200))
                        .addBus("RELOAD_CYLINDER", new BusAnimationSequence().addPos(0, 0, 0, 200).addPos(90, 0, 0, 100).addPos(90, 0, 0, 1700).addPos(0, 0, 0, 70))
                        .addBus("RELOAD_LIFT", new BusAnimationSequence().addPos(0, 0, 0, 350).addPos(-45, 0, 0, 250).addPos(-45, 0, 0, 350).addPos(-15, 0, 0, 200).addPos(-15, 0, 0, 1050).addPos(0, 0, 0, 100))
                        .addBus("RELOAD_JOLT", new BusAnimationSequence().addPos(0, 0, 0, 600).addPos(2, 0, 0, 50).addPos(0, 0, 0, 100))
                        .addBus("RELOAD_BULLETS", new BusAnimationSequence().addPos(0, 0, 0, 650).addPos(10, 0, 0, 300).addPos(10, 0, 0, 200).addPos(0, 0, 0, 700))
                        .addBus("RELOAD_BULLETS_CON", new BusAnimationSequence().addPos(1, 0, 0, 0).addPos(1, 0, 0, 950).addPos(0, 0, 0, 1 ) );
            case INSPECT:
            case JAMMED: return new BusAnimation()
                        .addBus("RELAOD_TILT", new BusAnimationSequence().addPos(-15, 0, 0, 100).addPos(65, 0, 0, 100).addPos(45, 0, 0, 50).addPos(0, 0, 0, 200).addPos(0, 0, 0, 200).addPos(-80, 0, 0, 100).addPos(-80, 0, 0, 100).addPos(0, 0, 0, 200))
                        .addBus("RELOAD_CYLINDER", new BusAnimationSequence().addPos(0, 0, 0, 200).addPos(90, 0, 0, 100).addPos(90, 0, 0, 450).addPos(0, 0, 0, 70));
            }

            return null;
    }

    /** {@code LAMBDA_LILMAC_ANIMS}. */
    private static BusAnimation lilmac(String type) {
            switch(type) {
            case EQUIP: return new BusAnimation().addBus("SPIN", new BusAnimationSequence().addPos(-360, 0, 0, 350));
            }

            return nopip(type);
    }

    /** {@code LAMBDA_ATLAS_ANIMS}. */
    private static BusAnimation atlas(String type) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(-90, 0, 0, 0).addPos(0, 0, 0, 350, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, 0, 50).addPos(0, 0, -3, 50).addPos(0, 0, 0, 250))
                    .addBus("HAMMER", new BusAnimationSequence().addPos(0, 0, 1, 50).addPos(0, 0, 1, 300).addPos(0, 0, 0, 200))
                    .addBus("DRUM", new BusAnimationSequence().addPos(0, 0, 0, 250).addPos(0, 0, 1, 200));
            case CYCLE_DRY: return new BusAnimation()
                    .addBus("HAMMER", new BusAnimationSequence().addPos(0, 0, 1, 50).addPos(0, 0, 1, 200).addPos(0, 0, 0, 200))
                    .addBus("DRUM", new BusAnimationSequence().addPos(0, 0, 0, 250).addPos(0, 0, 1, 200));
            case RELOAD: return new BusAnimation()
                    .addBus("LATCH", new BusAnimationSequence().addPos(0, 0, 90, 300).addPos(0, 0, 90, 2000).addPos(0, 0, 0, 150))
                    .addBus("FRONT", new BusAnimationSequence().addPos(0, 0, 0, 200).addPos(0, 0, 45, 150).addPos(0, 0, 45, 2000).addPos(0, 0, 0, 75))
                    .addBus("RELOAD_ROT", new BusAnimationSequence().addPos(0, 0, 0, 300).addPos(60, 0, 0, 500).addPos(60, 0, 0, 500).addPos(0, -90, -90, 0).addPos(0, -90, -90, 600).addPos(0, 0, 0, 300).addPos(0, 0, 0, 100).addPos(-45, 0, 0, 50).addPos(-45, 0, 0, 100).addPos(0, 0, 0, 300))
                    .addBus("RELOAD_MOVE", new BusAnimationSequence().addPos(0, 0, 0, 300).addPos(0, -15, 0, 1000).addPos(0, 0, 0, 450))
                    .addBus("DRUM_PUSH", new BusAnimationSequence().addPos(0, 0, 0, 1600).addPos(0, 0, -5, 0).addPos(0, 0, 0, 300));
            case INSPECT: return new BusAnimation()
                    .addBus("LATCH", new BusAnimationSequence().addPos(0, 0, 90, 300).addPos(0, 0, 90, 1000).addPos(0, 0, 0, 150))
                    .addBus("FRONT", new BusAnimationSequence().addPos(0, 0, 0, 200).addPos(0, 0, 45, 150).addPos(0, 0, 45, 1000).addPos(0, 0, 0, 75))
                    .addBus("RELOAD_ROT", new BusAnimationSequence().addPos(0, 0, 0, 300).addPos(45, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(45, 0, 0, 500).addPos(-45, 0, 0, 50).addPos(-45, 0, 0, 100).addPos(0, 0, 0, 300))
                    .addBus("RELOAD_MOVE", new BusAnimationSequence().addPos(0, 0, 0, 300).addPos(0, -2.5, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, -2.5, 0, 500).addPos(0, 0, 0, 350));
            case JAMMED: return new BusAnimation()
                    .addBus("LATCH", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(0, 0, 90, 300).addPos(0, 0, 90, 1000).addPos(0, 0, 0, 150))
                    .addBus("FRONT", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(0, 0, 0, 200).addPos(0, 0, 45, 150).addPos(0, 0, 45, 1000).addPos(0, 0, 0, 75))
                    .addBus("RELOAD_ROT", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(0, 0, 0, 300).addPos(45, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(45, 0, 0, 500).addPos(-45, 0, 0, 50).addPos(-45, 0, 0, 100).addPos(0, 0, 0, 300))
                    .addBus("RELOAD_MOVE", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(0, 0, 0, 300).addPos(0, -2.5, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, -2.5, 0, 500).addPos(0, 0, 0, 350));
            }

            return null;
    }

    /** {@code XFactory357.LAMBDA_DANI_ANIMS}: a three-turn equip spin, otherwise ATLAS. */
    private static BusAnimation dani(String type) {
        return switch (type) {
            case EQUIP -> new BusAnimation().addBus("EQUIP", new BusAnimationSequence()
                    .addPos(360 * 3, 0, 0, 1000, BusAnimationKeyframe.IType.SIN_DOWN));
            default -> atlas(type);
        };
    }

    /** {@code LAMBDA_TESLA_ANIMS}. */
    private static BusAnimation tesla(String type, int ammo, boolean aiming) {
            int amount = ammo;
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(60, 0, 0, 0).addPos(0, 0, 0, 1000, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, aiming ? -0.5 : -1, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("CYCLE", new BusAnimationSequence().addPos(0, 0, 0, 150).addPos(0, 0, 22.5, 350))
                    .addBus("COUNT", new BusAnimationSequence().addPos(amount, 0, 0, 0));
            case CYCLE_DRY: return new BusAnimation()
                    .addBus("CYCLE", new BusAnimationSequence().addPos(0, 0, 0, 150).addPos(0, 0, 22.5, 350));
            case INSPECT: return new BusAnimation()
                    .addBus("YOMI", new BusAnimationSequence().addPos(8, -4, 0, 0).addPos(4, -1, 0, 500, BusAnimationKeyframe.IType.SIN_DOWN).addPos(4, -1, 0, 1000).addPos(6, -6, 0, 500, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("SQUEEZE", new BusAnimationSequence().addPos(1, 1, 1, 0).addPos(1, 1, 1, 750).addPos(1, 1, 0.5, 125).addPos(1, 1, 1, 125));
            }

            return null;
    }

    /** {@code LAMBDA_TAU_ANIMS}. */
    private static BusAnimation tau(String type) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(45, 0, 0, 0).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL));
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, -0.5, 50).addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("ROTATE", new BusAnimationSequence().addPos(0, 0, -5, 50, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 5, 100, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 50, BusAnimationKeyframe.IType.SIN_UP));
            case ALT_CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, -3, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("ROTATE", new BusAnimationSequence().addPos(0, 0, -5, 50, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 5, 100, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 50, BusAnimationKeyframe.IType.SIN_UP));
            case CYCLE_DRY: return new BusAnimation();
            case INSPECT: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(2, 0, 0, 150, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("ROTATE", new BusAnimationSequence().addPos(0, 0, -360 * 3, 500 * 3, BusAnimationKeyframe.IType.SIN_DOWN));
            case SPINUP: return new BusAnimation()
                    .addBus("ROTATE", new BusAnimationSequence().addPos(0, 0, 360 * 6, 3000, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, 0, 0).addPos(0, 0, 360 * 40, 500 * 20));
            }

            return null;
    }

    /** {@code XFactoryAccelerator.LAMBDA_COILGUN_ANIMS}. */
    private static BusAnimation coilgun(String type, boolean aiming) {
        return switch (type) {
            case EQUIP -> new BusAnimation().addBus("RELOAD", new BusAnimationSequence()
                    .addPos(1, 0, 0, 0).addPos(0, 0, 0, 250));
            case CYCLE -> new BusAnimation().addBus("RECOIL", new BusAnimationSequence()
                    .addPos(aiming ? 0.5 : 1, 0, 0, 100).addPos(0, 0, 0, 200));
            case RELOAD -> new BusAnimation().addBus("RELOAD", new BusAnimationSequence()
                    .addPos(1, 0, 0, 250).addPos(1, 0, 0, 500).addPos(0, 0, 0, 250));
            default -> null;
        };
    }

    /** {@code LAMBDA_NI4NI_ANIMS}. */
    private static BusAnimation ni4ni(String type, boolean aiming) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(-360 * 2, 0, 0, 500));
            case CYCLE:
                return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(aiming ? -5 : -30, 0, 0, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("DRUM", new BusAnimationSequence().hold(50).addPos(0, 0, 120, 300, BusAnimationKeyframe.IType.SIN_FULL));
            case INSPECT: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(-360 * 3, 0, 0, 750).hold(100).addPos(0, 0, 0, 750));
            }

            return null;
    }

    /** {@code LAMBDA_FATMAN_ANIMS}. */
    private static BusAnimation fatman(String type) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(60, 0, 0, 0).addPos(0, 0, 0, 1000, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE:
                java.util.Random rand = new java.util.Random();
                return new BusAnimation()
                    .addBus("GAUGE", new BusAnimationSequence().addPos(0, 0, 135 + rand.nextInt(136), 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_DOWN))
                    .addBus("PISTON", new BusAnimationSequence().addPos(0, 0, 3, 100, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("NUKE", new BusAnimationSequence().addPos(0, 0, 3, 100, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, 0, 0));
            case RELOAD: return new BusAnimation()
                    .addBus("LID", new BusAnimationSequence().addPos(0, 0, 0, 250).addPos(0, 0, -45, 250, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, -45, 1200).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("HANDLE", new BusAnimationSequence().addPos(0, 0, -2, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, -2, 1700).addPos(0, 0, 0, 750, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("NUKE", new BusAnimationSequence().addPos(5, -4, 3, 0).addPos(5, -4, 3, 750).addPos(2, 0.5, 3, 500, BusAnimationKeyframe.IType.SIN_UP).addPos(1, 0.5, 3, 100).addPos(0, 0, 3, 100).addPos(0, 0, 3, 750).addPos(0, 0, 0, 750, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("PISTON", new BusAnimationSequence().addPos(0, 0, 3, 0).addPos(0, 0, 3, 2200).addPos(0, 0, 0, 750, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("EQUIP", new BusAnimationSequence().addPos(5, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 450).addPos(3, 0, 0, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 500).addPos(-10, 0, 0, 375, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 375, BusAnimationKeyframe.IType.SIN_UP));
            case JAMMED: return new BusAnimation()
                    .addBus("HANDLE", new BusAnimationSequence().addPos(0, 0, 0, 750).addPos(0, 0, -2, 250, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, -2, 250, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("EQUIP", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(-15, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL).addPos(-15, 0, 0, 1000).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL));
            case INSPECT: return new BusAnimation()
                    .addBus("HANDLE", new BusAnimationSequence().addPos(0, 0, 0, 250).addPos(0, 0, -2, 250, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, -2, 250, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("EQUIP", new BusAnimationSequence().addPos(-15, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL).addPos(-15, 0, 0, 1000).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL));
            }
            return null;
    }

    /** {@code LAMBDA_FOLLY_ANIMS}. */
    private static BusAnimation folly(String type) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(-60, 0, 0, 0).addPos(5, 0, 0, 1500, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL));
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, -4.5, 50).addPos(0, 0, -4.5, 500).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("LOAD", new BusAnimationSequence().addPos(0, 0, 0, 50).addPos(-25, 0, 0, 250, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 1000, BusAnimationKeyframe.IType.SIN_FULL));
            case RELOAD: return new BusAnimation()
                    .addBus("LOAD", new BusAnimationSequence().addPos(60, 0, 0, 1000, BusAnimationKeyframe.IType.SIN_FULL).addPos(60, 0, 0, 6000).addPos(0, 0, 0, 1000, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("SCREW", new BusAnimationSequence().addPos(0, 0, 0, 1000).addPos(0, 0, -135, 1000, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, -135, 4000).addPos(0, 0, 0, 1000, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("BREECH", new BusAnimationSequence().addPos(0, 0, 0, 1000).addPos(0, 0, -0.5, 1000, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, -4, -0.5, 1000, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, -4, -0.5, 2000).addPos(0, 0, -0.5, 1000, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 1000, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("SHELL", new BusAnimationSequence().addPos(0, -4, -4.5, 0).addPos(0, -4, -4.5, 3000).addPos(0, 0, -4.5, 1000, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_UP));
            }

            return null;
    }

    /** {@code LAMBDA_PANZERSCHRECK_ANIMS}. */
    private static BusAnimation panzerschreck(String type, int ammo) {
            boolean empty = ammo <= 0;
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(60, 0, 0, 0).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_DOWN));
            case RELOAD: return new BusAnimation()
                    .addBus("RELOAD", new BusAnimationSequence().addPos(90, 0, 0, 750, BusAnimationKeyframe.IType.SIN_FULL).addPos(90, 0, 0, 1000).addPos(0, 0, 0, 750, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("ROCKET", new BusAnimationSequence().addPos(0, -3, -6, 0).addPos(0, -3, -6, 750).addPos(0, 0, -6.5, 500, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 350, BusAnimationKeyframe.IType.SIN_UP));
            case JAMMED: empty = false;
            case INSPECT:
                return new BusAnimation()
                    .addBus("RELOAD", new BusAnimationSequence().addPos(90, 0, 0, 750, BusAnimationKeyframe.IType.SIN_FULL).addPos(90, 0, 0, 500).addPos(0, 0, 0, 750, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("ROCKET", new BusAnimationSequence().addPos(0, empty ? -3 : 0, 0, 0));
            }
            return null;
    }

    /** {@code LAMBDA_QUADRO_ANIMS}. */
    private static BusAnimation quadro(String type) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(60, 0, 0, 0).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, -0.5, 50).addPos(0, 0, 0, 50));
            case RELOAD: return new BusAnimation()
                    .addBus("RELOAD_ROTATE", new BusAnimationSequence().addPos(0, 0, 60, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 60, 1500).addPos(0, 0, 0, 750, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("RELOAD_PUSH", new BusAnimationSequence().addPos(-1, -1, 0, 0).addPos(-1, -1, 0, 500).addPos(-1, 0, 0, 350).addPos(0, 0, 0, 1000));
            case JAMMED:
            case INSPECT: return new BusAnimation()
                    .addBus("RELOAD_ROTATE", new BusAnimationSequence().addPos(0, 0, 60, 750, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 60, 500).addPos(0, 0, 0, 750, BusAnimationKeyframe.IType.SIN_FULL));
            }
            return null;
    }

    /** {@code LAMBDA_FLIEGERFAUST_ANIMS}. */
    private static BusAnimation fliegerfaust(String type, int ammo) {
            boolean empty = ammo <= 0;
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(60, 0, 0, 0).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, -0.125, 50, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_FULL));
            case RELOAD: return new BusAnimation()
                    .addBus("RELOAD", new BusAnimationSequence().addPos(75, 0, 0, 750, BusAnimationKeyframe.IType.SIN_FULL).hold(2750).addPos(0, 0, 0, 750, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("DRUM", new BusAnimationSequence().hold(1000).addPos(0, 0, -1, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, -4, -1, 500, BusAnimationKeyframe.IType.SIN_UP).hold(500).addPos(0, 0, -1, 500, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("DRUMROT", new BusAnimationSequence().hold(1500).addPos(-90, 0, 0, 500, BusAnimationKeyframe.IType.SIN_UP).hold(500).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_DOWN))
                    .addBus("RECOIL", new BusAnimationSequence().hold(3250).addPos(0, 0, 0.25, 150, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("UNLOADING", new BusAnimationSequence().setPos(1, 0, 0).hold(2500).setPos(0, 0, 0));
            case JAMMED: return new BusAnimation()
                    .addBus("RELOAD", new BusAnimationSequence().hold(500).addPos(75, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).hold(1500).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("DRUM", new BusAnimationSequence().hold(1250).addPos(0, 0, -1, 250, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("RECOIL", new BusAnimationSequence().hold(1750).addPos(0, 0, 0.25, 150, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("UNLOADING", new BusAnimationSequence().setPos(1, 0, 0).hold(1750).setPos(0, 0, 0));
            case INSPECT:
                return new BusAnimation()
                    .addBus("RELOAD", new BusAnimationSequence().addPos(75, 0, 0, 750, BusAnimationKeyframe.IType.SIN_FULL).hold(500).addPos(0, 0, 0, 750, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("ROCKET", new BusAnimationSequence().addPos(0, empty ? -3 : 0, 0, 0));
            }
            return null;
    }

    /** {@code LAMBDA_MISSILE_LAUNCHER_ANIMS}. */
    private static BusAnimation missileLauncher(String type) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(60, 0, 0, 0).addPos(0, 0, 0, 1000, BusAnimationKeyframe.IType.SIN_DOWN));
            case RELOAD: return new BusAnimation()
                    .addBus("BARREL", new BusAnimationSequence().addPos(0, 0, 1.5, 150).addPos(0, 0, 1.5, 2100).addPos(0, 0, 0, 150))
                    .addBus("OPEN", new BusAnimationSequence().addPos(0, 0, 0, 250).addPos(90, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(90, 0, 0, 1000).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("EQUIP", new BusAnimationSequence().addPos(0, 0, 0, 2250).addPos(-1, 0, 0, 150, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("MISSILE", new BusAnimationSequence().addPos(-10, 0, 0, 0).addPos(-10, 0, 0, 750).addPos(3, 0, 2, 0).addPos(0, 0, -6, 350, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 350, BusAnimationKeyframe.IType.SIN_UP));
            case JAMMED:
            case INSPECT: return new BusAnimation()
                    .addBus("BARREL", new BusAnimationSequence().addPos(0, 0, 1.5, 150).addPos(0, 0, 1.5, 1350).addPos(0, 0, 0, 150))
                    .addBus("OPEN", new BusAnimationSequence().addPos(0, 0, 0, 250).addPos(90, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(90, 0, 0, 250).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("EQUIP", new BusAnimationSequence().addPos(0, 0, 0, 1500).addPos(-1, 0, 0, 150, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_UP));
            }
            return null;
    }

    /** {@code LAMBDA_DRILL_ANIMS}. */
    private static BusAnimation drill(String type, double deploy, double speed, double spin) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().setPos(-1, 0, 0).addPos(0, 0, 0, 750, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE:
                return new BusAnimation()
                        .addBus("DEPLOY", new BusAnimationSequence().setPos(deploy, 0, 0).addPos(1, 0, 0, (int) (500 * (1 - deploy)), BusAnimationKeyframe.IType.SIN_FULL).hold(1000).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                        .addBus("SPIN", new BusAnimationSequence().setPos(spin, 0, 0).addPos(spin + 360 * 1.5, 0, 0, 1500).addPos(360 * 3, 0, 0, 750 + (int) (1000 * (1D - spin / 360D)), BusAnimationKeyframe.IType.SIN_DOWN))
                        .addBus("SPEED", new BusAnimationSequence().setPos(speed, 0, 0).addPos(1, 0, 0, 500).hold(1000).addPos(0, 0, 0, 750 + (int) (1000 * (1D - spin / 360D)), BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE_DRY: return new BusAnimation()
                    .addBus("DEPLOY", new BusAnimationSequence().addPos(0.25, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("SPIN", new BusAnimationSequence().addPos(360 * 1, 0, 0, 1500, BusAnimationKeyframe.IType.SIN_DOWN))
                    .addBus("SPEED", new BusAnimationSequence().addPos(0.75, 0, 0, 250).addPos(0, 0, 0, 1000, BusAnimationKeyframe.IType.SIN_DOWN));
            case INSPECT: return new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().addPos(-45, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).hold(1000).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_DOWN));
            }
        
            return null;
    }

    /** {@code LAMBDA_CHEMTHROWER_ANIMS}. */
    private static BusAnimation chemthrower(String type) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(-45, 0, 0, 0).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_DOWN));
            }

            return null;
    }

    /** {@code LAMBDA_M2_ANIMS}. */
    private static BusAnimation m2(String type) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(80, 0, 0, 0).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL));
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, -0.25, 25).addPos(0, 0, 0, 75));
            }

            return null;
    }

    /** {@code LAMBDA_FLAREGUN_ANIMS}. */
    private static BusAnimation flaregun(String type) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(-90, 0, 0, 0).addPos(0, 0, 0, 350, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, 0, 50).addPos(0, 0, -3, 50).addPos(0, 0, 0, 250))
                    .addBus("HAMMER", new BusAnimationSequence().addPos(15, 0, 0, 50).addPos(15, 0, 0, 550).addPos(0, 0, 0, 100));
            case CYCLE_DRY: return new BusAnimation()
                    .addBus("HAMMER", new BusAnimationSequence().addPos(15, 0, 0, 50).addPos(15, 0, 0, 550).addPos(0, 0, 0, 100));
            case RELOAD: return new BusAnimation()
                    .addBus("OPEN", new BusAnimationSequence().addPos(45, 0, 0, 200, BusAnimationKeyframe.IType.SIN_FULL).addPos(45, 0, 0, 750).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("SHELL", new BusAnimationSequence().addPos(4, -8, -4, 0).addPos(4, -8, -4, 200).addPos(0, 0, -5, 500, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("FLIP", new BusAnimationSequence().addPos(0, 0, 0, 200).addPos(25, 0, 0, 200, BusAnimationKeyframe.IType.SIN_DOWN).addPos(25, 0, 0, 800).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.SIN_DOWN));
            case JAMMED: return new BusAnimation()
                    .addBus("OPEN", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(45, 0, 0, 200, BusAnimationKeyframe.IType.SIN_FULL).addPos(45, 0, 0, 500).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("FLIP", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(0, 0, 0, 200).addPos(25, 0, 0, 200, BusAnimationKeyframe.IType.SIN_DOWN).addPos(25, 0, 0, 550).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.SIN_DOWN));
            case INSPECT: return new BusAnimation()
                    .addBus("FLIP", new BusAnimationSequence().addPos(-360 * 3, 0, 0, 1500, BusAnimationKeyframe.IType.SIN_FULL));
            }

            return null;
    }

    /** {@code LAMBDA_MK108_ANIMS}. */
    private static BusAnimation mk108(String type, int ammo) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().setPos(45, 0, 0).addPos(0, 0, 0, 1000, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE:
                int amount = ammo;
                return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().hold(50).addPos(0, 0, -0.25, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("BARREL", new BusAnimationSequence().addPos(0, 0, -1, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("CYCLE", new BusAnimationSequence().addPos(0, 0, 0, 100).addPos(1, 0, 0, 150))
                    .addBus("SHELLS", new BusAnimationSequence().setPos(amount - 1, 0, 0));
            case CYCLE_DRY: return new BusAnimation()
                    .addBus("HAMMER", new BusAnimationSequence().addPos(15, 0, 0, 50).addPos(15, 0, 0, 550).addPos(0, 0, 0, 100));
            case RELOAD: return new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().addPos(10, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).holdUntil(1250).addPos(-50, 0, 0, 750, BusAnimationKeyframe.IType.SIN_FULL).holdUntil(5500).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).hold(500).addPos(1, 0, 0, 100, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("LID", new BusAnimationSequence().addPos(60, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).holdUntil(6000).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("BELT", new BusAnimationSequence().setPos(1, 0, 0).hold(500).addPos(0, 0, 0, 750, BusAnimationKeyframe.IType.SIN_UP).holdUntil(4500).addPos(1, 0, 0, 750, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("DRUM", new BusAnimationSequence().hold(2000).addPos(2.5, 0, 0, 500, BusAnimationKeyframe.IType.SIN_DOWN).addPos(2.5, -2, -8, 500, BusAnimationKeyframe.IType.SIN_UP).setPos(4, -3, -8).addPos(2.5, 0, 0, 1000, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_UP));
            case JAMMED: return new BusAnimation()
                    .addBus("LID", new BusAnimationSequence().hold(250).addPos(45, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("LIFT", new BusAnimationSequence().hold(1000).addPos(1, 0, 0, 100, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_FULL));
            case INSPECT:
                int yeetHorizontal = 750;
                int untilImpact = yeetHorizontal * 9 / 15;
                int delay = 250;
                int height = 6;
                int arcUp = untilImpact * 5 / 8;
                int arcDown = untilImpact * 3 / 8;
                return new BusAnimation()
                        .addBus("LIFT", new BusAnimationSequence().hold(untilImpact).addPos(1, 0, 0, 50, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL).hold(delay - 150).addPos(1, 0, 0, 50, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL).hold(delay - 150).addPos(1, 0, 0, 50, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL))
                        .addBus("GRENH1", new BusAnimationSequence().setPos(9, 0, 0).addPos(-6, 0, 0, yeetHorizontal))
                        .addBus("GRENV1", new BusAnimationSequence().setPos(0, -2, 0).addPos(0, height, 0, arcUp, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 2, 0, arcDown, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 3, 0, yeetHorizontal - untilImpact, BusAnimationKeyframe.IType.SIN_DOWN))
                        .addBus("GRENS1", new BusAnimationSequence().addPos(360 * 2, 0, 0, untilImpact).setPos(0, 0, 0).addPos(360 * 1, 0, 0, yeetHorizontal - untilImpact))
                        .addBus("GRENH2", new BusAnimationSequence().setPos(9, 0, 0).hold(delay).addPos(-6, 0, 0, yeetHorizontal))
                        .addBus("GRENV2", new BusAnimationSequence().setPos(0, -2, 0).hold(delay).addPos(0, height, 0, arcUp, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 2, 0, arcDown, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 3, 0, yeetHorizontal - untilImpact, BusAnimationKeyframe.IType.SIN_DOWN))
                        .addBus("GRENS2", new BusAnimationSequence().hold(delay).addPos(360 * 2, 0, 0, untilImpact).setPos(0, 0, 0).addPos(360 * 1, 0, 0, yeetHorizontal - untilImpact))
                        .addBus("GRENH3", new BusAnimationSequence().setPos(9, 0, 0).hold(delay * 2).addPos(-6, 0, 0, yeetHorizontal))
                        .addBus("GRENV3", new BusAnimationSequence().setPos(0, -2, 0).hold(delay * 2).addPos(0, height, 0, arcUp, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 2, 0, arcDown, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 3, 0, yeetHorizontal - untilImpact, BusAnimationKeyframe.IType.SIN_DOWN))
                        .addBus("GRENS3", new BusAnimationSequence().hold(delay * 2).addPos(360 * 2, 0, 0, untilImpact).setPos(0, 0, 0).addPos(360 * 1, 0, 0, yeetHorizontal - untilImpact));
            }
            return null;
    }

    /** {@code LAMBDA_AMAT_ANIMS}. */
    private static BusAnimation amat(String type) {
            double turn = -60;
            double pullAmount = -2.5;
            double side = 4;
            double down = -2;
            double detach = 0.5;
            double apex = 7;
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(45, 0, 0, 0).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("BIPOD", new BusAnimationSequence().hold(500).addPos(80, 0, 0, 350).addPos(80, 25, 0, 150));
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, -0.5, 50, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("BOLT_TURN", new BusAnimationSequence().hold(250).addPos(0, 0, turn, 150).hold(700).addPos(0, 0, 0, 150))
                    .addBus("BOLT_PULL", new BusAnimationSequence().hold(350).addPos(0, 0, pullAmount, 250, BusAnimationKeyframe.IType.SIN_UP).hold(250).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.LINEAR))
                    .addBus("LIFT", new BusAnimationSequence().hold(600).addPos(-3, 0, 0, 150, BusAnimationKeyframe.IType.SIN_DOWN).hold(300).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL));
            case CYCLE_DRY: return new BusAnimation()
                    .addBus("BOLT_TURN", new BusAnimationSequence().hold(250).addPos(0, 0, turn, 150).hold(700).addPos(0, 0, 0, 150))
                    .addBus("BOLT_PULL", new BusAnimationSequence().hold(350).addPos(0, 0, pullAmount, 250, BusAnimationKeyframe.IType.SIN_UP).hold(250).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.LINEAR))
                    .addBus("LIFT", new BusAnimationSequence().hold(600).addPos(-3, 0, 0, 150, BusAnimationKeyframe.IType.SIN_DOWN).hold(300).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL));
            case RELOAD: return new BusAnimation()
                    .addBus("MAG", new BusAnimationSequence().addPos(0, -10, 0, 350, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, 0, 650, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("LIFT", new BusAnimationSequence().hold(1000).addPos(-2, 0, 0, 150, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL).hold(450).addPos(-3, 0, 0, 150, BusAnimationKeyframe.IType.SIN_DOWN).hold(300).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("BOLT_TURN", new BusAnimationSequence().hold(1500).addPos(0, 0, turn, 150).hold(700).addPos(0, 0, 0, 150))
                    .addBus("BOLT_PULL", new BusAnimationSequence().hold(1600).addPos(0, 0, pullAmount, 250, BusAnimationKeyframe.IType.SIN_UP).hold(250).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.LINEAR));
            case JAMMED: return new BusAnimation()
                    .addBus("LIFT", new BusAnimationSequence().hold(250).addPos(-15, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).holdUntil(1650).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("BOLT_TURN", new BusAnimationSequence().hold(250).addPos(0, 0, turn, 150).holdUntil(1250).addPos(0, 0, 0, 150))
                    .addBus("BOLT_PULL", new BusAnimationSequence().hold(350).addPos(0, 0, pullAmount, 250, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.LINEAR).addPos(0, 0, pullAmount, 250, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, 0, 200, BusAnimationKeyframe.IType.LINEAR));
            case INSPECT: return new BusAnimation()
                    .addBus("SCOPE_THROW", new BusAnimationSequence().addPos(0, detach, 0, 100, BusAnimationKeyframe.IType.SIN_FULL).addPos(side, down, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(side, down - 0.5, 0, 100).addPos(side, apex, 0, 350, BusAnimationKeyframe.IType.SIN_FULL).addPos(side, down - 0.5, 0, 350, BusAnimationKeyframe.IType.SIN_DOWN).addPos(side, down, 0, 100).hold(250).addPos(0, detach, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("SCOPE_SPIN", new BusAnimationSequence().hold(700).addPos(-360, 0, 0, 700));
            }

            return null;
    }

    /** {@code LAMBDA_BOLTER_ANIMS}. */
    private static BusAnimation bolter(String type) {
            switch(type) {
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(1, 0, 0, 25).addPos(0, 0, 0, 75));
            case RELOAD: return new BusAnimation()
                    .addBus("TILT", new BusAnimationSequence().addPos(1, 0, 0, 250).addPos(1, 0, 0, 1500).addPos(0, 0, 0, 250))
                    .addBus("MAG", new BusAnimationSequence().addPos(0, 0, 1, 500).addPos(1, 0, 1, 500).addPos(0, 0, 0, 500));
            case JAMMED: return new BusAnimation()
                    .addBus("TILT", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(1, 0, 0, 250).addPos(1, 0, 0, 700).addPos(0, 0, 0, 250))
                    .addBus("MAG", new BusAnimationSequence().addPos(0, 0, 0, 750).addPos(0.6, 0, 0, 250).addPos(0, 0, 0, 250));
            }

            return null;
    }

    /** {@code ArmorNCRPAMelee.playAnim}: the power-armor melee controller. */
    private static BusAnimation paMelee(String type) {
        return switch (type) {
            case EQUIP -> new BusAnimation().addBus("EQUIP", new BusAnimationSequence()
                    .setPos(-1, 0, 0).addPos(0, 0, 0, 750, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE -> new BusAnimation()
                    .addBus("SWINGRIGHT", new BusAnimationSequence()
                            .addPos(1, 0, 0, 250, BusAnimationKeyframe.IType.SIN_DOWN)
                            .addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("SWINGLEFT", new BusAnimationSequence().addPos(0, 0, 0, 500)
                            .addPos(1, 0, 0, 250, BusAnimationKeyframe.IType.SIN_DOWN)
                            .addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL));
            case ALT_CYCLE -> new BusAnimation()
                    .addBus("SWEEPTURN", new BusAnimationSequence()
                            .addPos(1, 0, 0, 100, BusAnimationKeyframe.IType.LINEAR).hold(350)
                            .addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.LINEAR))
                    .addBus("SWEEPCUT", new BusAnimationSequence().hold(100)
                            .addPos(1, 0, 0, 250, BusAnimationKeyframe.IType.SIN_DOWN).hold(100)
                            .addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL));
            default -> null;
        };
    }

    /** {@code LAMBDA_DEBUG_ANIMS}. */
    private static BusAnimation debugGun(String type) {
            switch(type) {
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, 0, 50).addPos(0, 0, -3, 50).addPos(0, 0, 0, 250))
                    .addBus("HAMMER", new BusAnimationSequence().addPos(0, 0, 1, 50).addPos(0, 0, 1, 400).addPos(0, 0, 0, 200))
                    .addBus("DRUM", new BusAnimationSequence().addPos(0, 0, 0, 450).addPos(0, 0, 1, 200));
            case CYCLE_DRY: return new BusAnimation()
                    .addBus("HAMMER", new BusAnimationSequence().addPos(0, 0, 1, 50).addPos(0, 0, 1, 300 + 100).addPos(0, 0, 0, 200))
                    .addBus("DRUM", new BusAnimationSequence().addPos(0, 0, 0, 450).addPos(0, 0, 1, 200));
            case EQUIP: return new BusAnimation().addBus("ROTATE", new BusAnimationSequence().addPos(-360, 0, 0, 350));
            case RELOAD: return new BusAnimation()
                        .addBus("RELAOD_TILT", new BusAnimationSequence().addPos(-15, 0, 0, 100).addPos(65, 0, 0, 100).addPos(45, 0, 0, 50).addPos(0, 0, 0, 200).addPos(0, 0, 0, 1450).addPos(-80, 0, 0, 100).addPos(-80, 0, 0, 100).addPos(0, 0, 0, 200))
                        .addBus("RELOAD_CYLINDER", new BusAnimationSequence().addPos(0, 0, 0, 200).addPos(90, 0, 0, 100).addPos(90, 0, 0, 1700).addPos(0, 0, 0, 70))
                        .addBus("RELOAD_LIFT", new BusAnimationSequence().addPos(0, 0, 0, 350).addPos(-45, 0, 0, 250).addPos(-45, 0, 0, 350).addPos(-15, 0, 0, 200).addPos(-15, 0, 0, 1050).addPos(0, 0, 0, 100))
                        .addBus("RELOAD_JOLT", new BusAnimationSequence().addPos(0, 0, 0, 600).addPos(2, 0, 0, 50).addPos(0, 0, 0, 100))
                        .addBus("RELOAD_BULLETS", new BusAnimationSequence().addPos(0, 0, 0, 650).addPos(10, 0, 0, 300).addPos(10, 0, 0, 200).addPos(0, 0, 0, 700))
                        .addBus("RELOAD_BULLETS_CON", new BusAnimationSequence().addPos(1, 0, 0, 0).addPos(1, 0, 0, 950).addPos(0, 0, 0, 1 ) );
            case INSPECT:
            case JAMMED: return new BusAnimation()
                        .addBus("RELAOD_TILT", new BusAnimationSequence().addPos(-15, 0, 0, 100).addPos(65, 0, 0, 100).addPos(45, 0, 0, 50).addPos(0, 0, 0, 200).addPos(0, 0, 0, 200).addPos(-80, 0, 0, 100).addPos(-80, 0, 0, 100).addPos(0, 0, 0, 200))
                        .addBus("RELOAD_CYLINDER", new BusAnimationSequence().addPos(0, 0, 0, 200).addPos(90, 0, 0, 100).addPos(90, 0, 0, 450).addPos(0, 0, 0, 70));
            }

            return null;
    }

    /** Seamless drill continuation: the current bus values seed the next animation. */
    public static BusAnimation drillAnimation(String type, double deploy, double speed, double spin) {
        return drill(type, deploy, speed, spin);
    }

    /** {@code LAMBDA_LASER_PISTOL}. */
    private static BusAnimation laserPistol(String type) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(60, 0, 0, 0).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, -0.5, 50, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_FULL));
            case RELOAD: return new BusAnimation()
                    .addBus("LATCH", new BusAnimationSequence().addPos(0, -20, 0, 100).hold(1900).addPos(0, 0, 0, 100))
                    .addBus("LIFT", new BusAnimationSequence().hold(100).addPos(-45, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL).hold(500).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("JOLT", new BusAnimationSequence().hold(350).addPos(0, 0, 0.5, 100, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, -1.5, 100, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_FULL).holdUntil(2100).addPos(-0.0625, 0, 0, 50, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("BATTERY", new BusAnimationSequence().hold(550).addPos(0, 0, 5, 250).hold(550).setPos(0, -2, -2).addPos(0, 0, -2, 250, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_UP));
            case JAMMED: return new BusAnimation()
                    .addBus("LATCH", new BusAnimationSequence().hold(500).addPos(0, -20, 0, 100).hold(250).addPos(0, 0, 0, 100))
                    .addBus("JOLT", new BusAnimationSequence().hold(950).addPos(-0.0625, 0, 0, 50, BusAnimationKeyframe.IType.SIN_UP).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL))
                    .addBus("EQUIP", new BusAnimationSequence().hold(1500).addPos(7.5, 0, 0, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL));
            case INSPECT: return new BusAnimation()
                    .addBus("SWIRL", new BusAnimationSequence().addPos(-720, 0, 0, 750, BusAnimationKeyframe.IType.SIN_FULL).hold(500).addPos(0, 0, 0, 750, BusAnimationKeyframe.IType.SIN_FULL));
            }
            return null;
    }

    /** {@code LAMBDA_LASRIFLE}. */
    private static BusAnimation lasrifle(String type) {
            switch(type) {
            case EQUIP: return new BusAnimation()
                    .addBus("EQUIP", new BusAnimationSequence().addPos(60, 0, 0, 0).addPos(0, 0, 0, 500, BusAnimationKeyframe.IType.SIN_DOWN));
            case CYCLE: return new BusAnimation()
                    .addBus("RECOIL", new BusAnimationSequence().addPos(0, 0, -0.5, 50, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 150, BusAnimationKeyframe.IType.SIN_FULL));
            case RELOAD: return new BusAnimation()
                    .addBus("LEVER", new BusAnimationSequence().addPos(-90, 0, 0, 350, BusAnimationKeyframe.IType.SIN_UP).addPos(-90, 0, 0, 1500).addPos(0, 0, 0, 350, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("MAG", new BusAnimationSequence().addPos(0, 0, 0, 350).addPos(0, -5, 0, 350, BusAnimationKeyframe.IType.SIN_UP).addPos(0, -5, 0, 500).addPos(0, -0.25, 0, 500, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, -0.25, 0, 150).addPos(0, 0, 0, 350))
                    .addBus("EQUIP", new BusAnimationSequence().addPos(0, 0, 0, 1700).addPos(-2, 0, 0, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL));
            case JAMMED: return new BusAnimation()
                    .addBus("LEVER", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(-90, 0, 0, 350, BusAnimationKeyframe.IType.SIN_UP).addPos(-90, 0, 0, 600).addPos(0, 0, 0, 350, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("MAG", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(0, 0, 0, 350).addPos(0, -2, 0, 200, BusAnimationKeyframe.IType.SIN_UP).addPos(0, -0.25, 0, 250, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, -0.25, 0, 150).addPos(0, 0, 0, 350))
                    .addBus("EQUIP", new BusAnimationSequence().addPos(0, 0, 0, 500).addPos(0, 0, 0, 800).addPos(-2, 0, 0, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL));
            case INSPECT: return new BusAnimation()
                    .addBus("LEVER", new BusAnimationSequence().addPos(-90, 0, 0, 350, BusAnimationKeyframe.IType.SIN_UP).addPos(-90, 0, 0, 600).addPos(0, 0, 0, 350, BusAnimationKeyframe.IType.SIN_UP))
                    .addBus("MAG", new BusAnimationSequence().addPos(0, 0, 0, 350).addPos(0, -2, 0, 200, BusAnimationKeyframe.IType.SIN_UP).addPos(0, -0.25, 0, 250, BusAnimationKeyframe.IType.SIN_FULL).addPos(0, -0.25, 0, 150).addPos(0, 0, 0, 350))
                    .addBus("EQUIP", new BusAnimationSequence().addPos(0, 0, 0, 800).addPos(-2, 0, 0, 100, BusAnimationKeyframe.IType.SIN_DOWN).addPos(0, 0, 0, 100, BusAnimationKeyframe.IType.SIN_FULL));
            }

            return null;
    }

    public static boolean isMinigun(String gunId) {
        return gunId.startsWith("gun_minigun");
    }

    private GunAnimationData() { }
}
