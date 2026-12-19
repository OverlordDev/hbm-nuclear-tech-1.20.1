package com.hbm.port.client.anim;

import com.hbm.port.HbmPort;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The ported Sedna animation bus: keyframe timing, interpolation types and bus lookup. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AnimationBusGameTests {
    private static final double EPSILON = 1.0E-6D;

    private static boolean close(double actual, double expected) {
        return Math.abs(actual - expected) <= EPSILON;
    }

    @GameTest(template = "empty")
    public static void linearKeyframesInterpolateAndHoldTheLastValue(GameTestHelper helper) {
        BusAnimationSequence sequence = new BusAnimationSequence();
        sequence.addKeyframe(BusAnimationSequence.Dimension.TX, 0, 0);
        sequence.addKeyframe(BusAnimationSequence.Dimension.TX, 10, 100);
        double[] at = sequence.getTransformation(50);
        if (!close(at[0], 5D) || !close(sequence.getTransformation(100)[0], 10D)
                || !close(sequence.getTransformation(500)[0], 10D)) {
            helper.fail("Linear interpolation changed: " + at[0]);
            return;
        }
        double[] untouched = sequence.getTransformation(0);
        if (!close(untouched[6], 1D) || !close(untouched[7], 1D) || !close(untouched[8], 1D)) {
            helper.fail("Default scale must be 1");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void constantKeyframesSnapAndSineCurvesDiffer(GameTestHelper helper) {
        // A CONSTANT keyframe holds its own value during the following segment.
        BusAnimationSequence constant = new BusAnimationSequence();
        constant.addKeyframe(BusAnimationSequence.Dimension.TX, 0, 0);
        constant.addKeyframe(BusAnimationSequence.Dimension.TX,
                new BusAnimationKeyframe(10, 100, BusAnimationKeyframe.IType.CONSTANT));
        constant.addKeyframe(BusAnimationSequence.Dimension.TX, 20, 100);
        if (!close(constant.getTransformation(50)[0], 5D) || !close(constant.getTransformation(150)[0], 10D)
                || !close(constant.getTransformation(200)[0], 20D)) {
            helper.fail("Constant interpolation changed");
            return;
        }
        BusAnimationSequence sine = new BusAnimationSequence();
        sine.addKeyframe(BusAnimationSequence.Dimension.TX, 0, 0);
        sine.addKeyframe(BusAnimationSequence.Dimension.TX,
                new BusAnimationKeyframe(10, 100, BusAnimationKeyframe.IType.SIN_FULL));
        // SIN_FULL is the first half of a sine peak: at a quarter of the time it already
        // covers (1 - cos(pi/4)) / 2 of the distance, unlike the linear 0.25.
        if (!close(sine.getTransformation(25)[0], 10D * (1D - Math.cos(Math.PI / 4D)) / 2D)) {
            helper.fail("Sine interpolation changed: " + sine.getTransformation(25)[0]);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void busesAreAddressedByName(GameTestHelper helper) {
        BusAnimationSequence sequence = new BusAnimationSequence();
        sequence.addKeyframe(BusAnimationSequence.Dimension.RZ, 0, 0);
        sequence.addKeyframe(BusAnimationSequence.Dimension.RZ, 90, 100);
        BusAnimation animation = new BusAnimation().addBus("ROTATE", sequence);
        double[] rotation = animation.getTimedTransformation("ROTATE", 50);
        if (rotation == null || !close(rotation[5], 45D) || animation.getTimedTransformation("MISSING", 50) != null
                || animation.getDuration() != 100) {
            helper.fail("Bus lookup or duration changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void gunAnimationRailsExpireAndMatchTheItem(GameTestHelper helper) {
        GunAnimations.clear();
        long now = 1000L;
        BusAnimationSequence sequence = new BusAnimationSequence();
        sequence.addPos(0, 0, -1, 100);
        sequence.addPos(0, 0, 0, 100);
        BusAnimation animation = new BusAnimation().addBus("RECOIL", sequence);
        GunAnimations.start(3, 1, "hbm:gun_debug", animation, false, now);
        double[] at = GunAnimations.getTransformation("RECOIL", 3, 1, "hbm:gun_debug", now + 50);
        if (GunAnimations.get(3, 1, "hbm:gun_debug", now + 50) == null || at[2] >= 0D || at[2] < -1D) {
            helper.fail("The recoil rail did not interpolate: " + at[2]);
            return;
        }
        if (GunAnimations.get(3, 1, "hbm:other", now + 50) != null) {
            helper.fail("Switching items must cancel the rail");
            return;
        }
        GunAnimations.start(3, 1, "hbm:gun_debug", animation, false, now);
        if (GunAnimations.get(3, 1, "hbm:gun_debug", now + 1000) != null) {
            helper.fail("A finished animation must be dropped");
            return;
        }
        GunAnimations.clear();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void minigunAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation cycle = GunAnimationData.forGun("gun_minigun", GunAnimationData.CYCLE, false, 30);
        if (cycle == null || cycle.getBus("ROTATE") == null || cycle.getBus("RECOIL") == null
                || GunAnimationData.forGun("not_a_gun", GunAnimationData.CYCLE, false, 10) != null
                || GunAnimationData.forGun("gun_minigun", "UNKNOWN", false, 30) != null) {
            helper.fail("minigun animation data changed");
            return;
        }
        BusAnimation mas36 = GunAnimationData.forGun("gun_mas36", GunAnimationData.CYCLE, false, 5);
        if (mas36 == null || mas36.getBus("BOLT_TURN") == null || mas36.getBus("BOLT_PULL") == null
                || mas36.getBus("LIFT") == null || mas36.getBus("BULLET") == null) {
            helper.fail("mas36 animation data changed");
            return;
        }
        // The original defines ROTATE with addPos and the renderer uses the Z position as an angle.
        double[] rotate = cycle.getTimedTransformation("ROTATE", 1050);
        if (rotate == null || Math.abs(rotate[2] - 720D) > 1.0E-6D) {
            helper.fail("The minigun ROTATE bus does not reach 720 degrees: "
                    + (rotate == null ? "null" : rotate[2]));
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void uziAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_uzi", GunAnimationData.RELOAD, false, 0);
        if (reload == null || reload.getBus("MAG") == null || reload.getBus("LIFT") == null
                || reload.getBus("SLIDE") == null || reload.getBus("BULLET") == null
                || GunAnimationData.forGun("gun_uzi", GunAnimationData.CYCLE, true, 10).getBus("RECOIL") == null
                || GunAnimationData.forGun("gun_uzi_akimbo", GunAnimationData.EQUIP, false, 10)
                        .getBus("STOCKFRONT") == null) {
            helper.fail("uzi animation data changed");
            return;
        }
        double[] mag = reload.getTimedTransformation("MAG", 600);
        if (mag == null || Math.abs(mag[1] + 10D) > 1.0E-6D) {
            helper.fail("The uzi magazine bus does not hold its lowered position: "
                    + (mag == null ? "null" : mag[1]));
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void greasegunAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_greasegun", GunAnimationData.RELOAD, false, 0);
        if (reload == null || reload.getBus("MAG") == null || reload.getBus("HANDLE") == null
                || reload.getBus("TURN") == null || reload.getBus("BULLET") == null) {
            helper.fail("greasegun reload data changed");
            return;
        }
        BusAnimation cycle = GunAnimationData.forGun("gun_greasegun", GunAnimationData.CYCLE, false, 5);
        if (cycle == null || cycle.getBus("FLAP") == null || cycle.getBus("RECOIL") == null) {
            helper.fail("greasegun cycle data changed");
            return;
        }
        double[] flap = cycle.getTimedTransformation("FLAP", 150);
        if (flap == null || Math.abs(flap[2] - 5D) > 1.0E-6D) {
            helper.fail("The greasegun flap bus changed: " + (flap == null ? "null" : flap[2]));
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void jsonAnimationFilesLoadIntoGunBuses(GameTestHelper helper) {
        BusAnimation spas = GunAnimationData.forGun("gun_spas12", GunAnimationData.CYCLE, false, 5);
        BusAnimation lag = GunAnimationData.forGun("gun_lag", GunAnimationData.CYCLE, false, 5);
        if (spas == null || spas.getDuration() <= 0 || lag == null || lag.getDuration() <= 0) {
            helper.fail("The JSON animations did not load: spas="
                    + (spas == null ? "null" : spas.getDuration()) + " lag="
                    + (lag == null ? "null" : lag.getDuration()));
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void jsonAnimationGunsResolveTheirBuses(GameTestHelper helper) {
        String[][] cases = {
                {"gun_am180", GunAnimationData.CYCLE}, {"gun_am180", GunAnimationData.RELOAD},
                {"gun_stg77", GunAnimationData.RELOAD}, {"gun_congolake", GunAnimationData.CYCLE},
                {"gun_congolake", GunAnimationData.RELOAD}, {"gun_flamer", GunAnimationData.RELOAD}};
        for (String[] testCase : cases) {
            BusAnimation animation = GunAnimationData.forGun(testCase[0], testCase[1], false, 5);
            if (animation == null || animation.getDuration() <= 0) {
                helper.fail(testCase[0] + " " + testCase[1] + " did not load from its JSON");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void liberatorAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_liberator", GunAnimationData.RELOAD, false, 0);
        if (reload == null || reload.getBus("LATCH") == null || reload.getBus("BREAK") == null
                || reload.getBus("SHELL1") == null || reload.getBus("SHELL4") == null) {
            helper.fail("liberator reload data changed");
            return;
        }
        BusAnimation one = GunAnimationData.forGun("gun_liberator", GunAnimationData.RELOAD, false, 1);
        double[] shell = one.getTimedTransformation("SHELL2", 100);
        if (shell == null || Math.abs(shell[1] + 4D) > 1.0E-6D) {
            helper.fail("liberator shell bus changed: " + (shell == null ? "null" : shell[1]));
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shredderAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_autoshotgun", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("MAG") == null || reload.getBus("LIFT") == null) {
            helper.fail("shredder reload data changed");
            return;
        }
        BusAnimation inspect = GunAnimationData.forGun("gun_autoshotgun_shredder", GunAnimationData.INSPECT, false, 5);
        if (inspect == null || inspect.getBus("SPEEN") == null || inspect.getBus("MAG") == null) {
            helper.fail("shredder inspect data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sexyAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_autoshotgun_sexy", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("MAG") == null || reload.getBus("HOOD") == null
                || reload.getBus("BELT") == null) {
            helper.fail("sexy reload data changed");
            return;
        }
        BusAnimation cycle = GunAnimationData.forGun("gun_autoshotgun_sexy", GunAnimationData.CYCLE, false, 5);
        if (cycle == null || cycle.getBus("SHELLS") == null || cycle.getBus("BARREL") == null) {
            helper.fail("sexy cycle data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mareslegAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_maresleg", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("LIFT") == null || reload.getBus("LEVER") == null
                || reload.getBus("SHELL") == null || reload.getBus("FLAG") == null) {
            helper.fail("maresleg reload data changed");
            return;
        }
        BusAnimation cycle = GunAnimationData.forGun("gun_maresleg", GunAnimationData.CYCLE, false, 5);
        if (cycle == null || cycle.getBus("SIGHT") == null || cycle.getBus("HAMMER") == null) {
            helper.fail("maresleg cycle data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mareslegShortAnimationDataFallsBackLikeTheOriginal(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_maresleg_akimbo", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("LIFT") == null) {
            helper.fail("maresleg short reload must fall back to the long maresleg data");
            return;
        }
        BusAnimation cycle = GunAnimationData.forGun("gun_maresleg_short", GunAnimationData.CYCLE, false, 5);
        if (cycle == null || cycle.getBus("SHELL") == null || cycle.getBus("FLIP") == null) {
            helper.fail("maresleg short cycle data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void starFAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation cycle = GunAnimationData.forGun("gun_star_f", GunAnimationData.CYCLE, true, 1);
        if (cycle == null || cycle.getBus("SLIDE") == null || cycle.getBus("HAMMER") == null
                || cycle.getBus("BULLET") == null) {
            helper.fail("star_f cycle data changed");
            return;
        }
        BusAnimation reload = GunAnimationData.forGun("gun_star_f_akimbo", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("TILT") == null || reload.getBus("MAG") == null
                || reload.getBus("TURN") == null) {
            helper.fail("star_f reload data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void doubleBarrelAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_double_barrel", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("TURN") == null || reload.getBus("BARREL") == null
                || reload.getBus("LEVER") == null || reload.getBus("SHELLS") == null
                || reload.getBus("SHELL_FLIP") == null) {
            helper.fail("double barrel reload data changed");
            return;
        }
        BusAnimation cycle = GunAnimationData.forGun("gun_double_barrel_sacred_dragon", GunAnimationData.CYCLE, false, 5);
        if (cycle == null || cycle.getBus("BUCKLE") == null || cycle.getBus("RECOIL") == null) {
            helper.fail("double barrel cycle data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void carbineAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_carbine", GunAnimationData.RELOAD, false, 0);
        if (reload == null || reload.getBus("MAG") == null || reload.getBus("LIFT") == null
                || reload.getBus("BULLET") == null) {
            helper.fail("carbine reload data changed");
            return;
        }
        BusAnimation cycle = GunAnimationData.forGun("gun_carbine", GunAnimationData.CYCLE, true, 5);
        if (cycle == null || cycle.getBus("SLIDE") == null || cycle.getBus("REL") == null) {
            helper.fail("carbine cycle data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void henryAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_henry", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("LIFT") == null || reload.getBus("TWIST") == null
                || reload.getBus("BULLET") == null) {
            helper.fail("henry reload data changed");
            return;
        }
        BusAnimation cycle = GunAnimationData.forGun("gun_henry_lincoln", GunAnimationData.CYCLE, false, 5);
        if (cycle == null || cycle.getBus("LEVER") == null || cycle.getBus("SIGHT") == null
                || cycle.getBus("HAMMER") == null) {
            helper.fail("henry cycle data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void g3AnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_g3", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("MAG") == null || reload.getBus("BOLT") == null
                || reload.getBus("HANDLE") == null || reload.getBus("LIFT") == null) {
            helper.fail("g3 reload data changed");
            return;
        }
        BusAnimation cycle = GunAnimationData.forGun("gun_g3", GunAnimationData.CYCLE, true, 5);
        if (cycle == null || cycle.getBus("RECOIL") == null || cycle.getBus("BOLT") == null) {
            helper.fail("g3 cycle data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hangmanAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_hangman", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("LID") == null || reload.getBus("MAG") == null
                || reload.getBus("BULLETS") == null || reload.getBus("ROLL") == null) {
            helper.fail("hangman reload data changed");
            return;
        }
        BusAnimation inspect = GunAnimationData.forGun("gun_hangman", GunAnimationData.INSPECT, false, 5);
        if (inspect == null || inspect.getBus("SMACK") == null || inspect.getBus("TURN") == null) {
            helper.fail("hangman inspect data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pepperboxAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation cycle = GunAnimationData.forGun("gun_pepperbox", GunAnimationData.CYCLE, false, 5);
        if (cycle == null || cycle.getBus("ROTATE") == null || cycle.getBus("HAMMER") == null
                || cycle.getBus("TRIGGER") == null) {
            helper.fail("pepperbox cycle data changed");
            return;
        }
        BusAnimation reload = GunAnimationData.forGun("gun_pepperbox", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("LOADER") == null || reload.getBus("TRANSLATE") == null
                || reload.getBus("SHOT") == null) {
            helper.fail("pepperbox reload data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lilmacAnimationDataUsesTheNopipFallback(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_heavy_revolver", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("RELOAD_CYLINDER") == null
                || reload.getBus("RELOAD_BULLETS") == null || reload.getBus("RELAOD_TILT") == null) {
            helper.fail("lilmac reload data changed");
            return;
        }
        BusAnimation equip = GunAnimationData.forGun("gun_heavy_revolver_lilmac", GunAnimationData.EQUIP, false, 5);
        if (equip == null || equip.getBus("SPIN") == null) {
            helper.fail("lilmac equip data changed");
            return;
        }
        BusAnimation cycle = GunAnimationData.forGun("gun_heavy_revolver", GunAnimationData.CYCLE, false, 5);
        if (cycle == null || cycle.getBus("DRUM") == null || cycle.getBus("HAMMER") == null) {
            helper.fail("lilmac cycle data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void atlasAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_light_revolver_atlas", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("RELOAD_ROT") == null || reload.getBus("RELOAD_MOVE") == null
                || reload.getBus("DRUM_PUSH") == null || reload.getBus("LATCH") == null) {
            helper.fail("atlas reload data changed");
            return;
        }
        BusAnimation cycle = GunAnimationData.forGun("gun_light_revolver_atlas", GunAnimationData.CYCLE, false, 5);
        if (cycle == null || cycle.getBus("DRUM") == null || cycle.getBus("HAMMER") == null) {
            helper.fail("atlas cycle data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void daniAnimationDataFallsBackToAtlas(GameTestHelper helper) {
        BusAnimation equip = GunAnimationData.forGun("gun_light_revolver_dani", GunAnimationData.EQUIP, false, 5);
        if (equip == null || equip.getBus("EQUIP") == null) {
            helper.fail("dani equip data changed");
            return;
        }
        BusAnimation reload = GunAnimationData.forGun("gun_light_revolver_dani", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("RELOAD_ROT") == null || reload.getBus("DRUM_PUSH") == null) {
            helper.fail("dani reload must fall back to the atlas data");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void teslaAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation cycle = GunAnimationData.forGun("gun_tesla_cannon", GunAnimationData.CYCLE, true, 5);
        if (cycle == null || cycle.getBus("CYCLE") == null || cycle.getBus("COUNT") == null) {
            helper.fail("tesla cycle data changed");
            return;
        }
        BusAnimation inspect = GunAnimationData.forGun("gun_tesla_cannon", GunAnimationData.INSPECT, false, 5);
        if (inspect == null || inspect.getBus("YOMI") == null || inspect.getBus("SQUEEZE") == null) {
            helper.fail("tesla inspect data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tauAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation cycle = GunAnimationData.forGun("gun_tau", GunAnimationData.CYCLE, false, 5);
        if (cycle == null || cycle.getBus("ROTATE") == null || cycle.getBus("RECOIL") == null) {
            helper.fail("tau cycle data changed");
            return;
        }
        BusAnimation spinup = GunAnimationData.forGun("gun_tau", GunAnimationData.SPINUP, false, 5);
        if (spinup == null || spinup.getBus("ROTATE") == null) {
            helper.fail("tau spin-up data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void coilgunAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation equip = GunAnimationData.forGun("gun_coilgun", GunAnimationData.EQUIP, false, 5);
        BusAnimation cycle = GunAnimationData.forGun("gun_coilgun", GunAnimationData.CYCLE, true, 5);
        BusAnimation reload = GunAnimationData.forGun("gun_coilgun", GunAnimationData.RELOAD, false, 5);
        if (equip == null || equip.getBus("RELOAD") == null
                || cycle == null || cycle.getBus("RECOIL") == null
                || reload == null || reload.getBus("RELOAD") == null) {
            helper.fail("coilgun animation data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ni4niAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation equip = GunAnimationData.forGun("gun_n_i_4_n_i", GunAnimationData.EQUIP, false, 5);
        BusAnimation cycle = GunAnimationData.forGun("gun_n_i_4_n_i", GunAnimationData.CYCLE, true, 5);
        if (equip == null || equip.getBus("EQUIP") == null
                || cycle == null || cycle.getBus("DRUM") == null || cycle.getBus("RECOIL") == null) {
            helper.fail("ni4ni animation data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fatmanAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_fatman", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("LID") == null || reload.getBus("HANDLE") == null
                || reload.getBus("NUKE") == null || reload.getBus("PISTON") == null) {
            helper.fail("fatman reload data changed");
            return;
        }
        BusAnimation cycle = GunAnimationData.forGun("gun_fatman", GunAnimationData.CYCLE, false, 5);
        if (cycle == null || cycle.getBus("GAUGE") == null || cycle.getBus("NUKE") == null) {
            helper.fail("fatman cycle data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void follyAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_folly", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("LOAD") == null || reload.getBus("SCREW") == null
                || reload.getBus("BREECH") == null || reload.getBus("SHELL") == null) {
            helper.fail("folly reload data changed");
            return;
        }
        BusAnimation cycle = GunAnimationData.forGun("gun_folly", GunAnimationData.CYCLE, false, 5);
        if (cycle == null || cycle.getBus("RECOIL") == null || cycle.getBus("LOAD") == null) {
            helper.fail("folly cycle data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void panzerschreckAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_panzerschreck", GunAnimationData.RELOAD, false, 0);
        if (reload == null || reload.getBus("RELOAD") == null || reload.getBus("ROCKET") == null) {
            helper.fail("panzerschreck reload data changed");
            return;
        }
        BusAnimation inspect = GunAnimationData.forGun("gun_panzerschreck", GunAnimationData.INSPECT, false, 0);
        if (inspect == null || inspect.getBus("ROCKET") == null) {
            helper.fail("panzerschreck inspect data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void quadroAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_quadro", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("RELOAD_ROTATE") == null || reload.getBus("RELOAD_PUSH") == null) {
            helper.fail("quadro reload data changed");
            return;
        }
        BusAnimation cycle = GunAnimationData.forGun("gun_quadro", GunAnimationData.CYCLE, false, 5);
        if (cycle == null || cycle.getBus("RECOIL") == null) {
            helper.fail("quadro cycle data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fliegerfaustAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_fliegerfaust", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("RELOAD") == null || reload.getBus("DRUM") == null
                || reload.getBus("DRUMROT") == null || reload.getBus("UNLOADING") == null) {
            helper.fail("fliegerfaust reload data changed");
            return;
        }
        BusAnimation inspect = GunAnimationData.forGun("gun_fliegerfaust", GunAnimationData.INSPECT, false, 0);
        if (inspect == null || inspect.getBus("ROCKET") == null) {
            helper.fail("fliegerfaust inspect data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void missileLauncherAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_missile_launcher", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("BARREL") == null || reload.getBus("OPEN") == null
                || reload.getBus("MISSILE") == null) {
            helper.fail("missile launcher reload data changed");
            return;
        }
        BusAnimation inspect = GunAnimationData.forGun("gun_missile_launcher_laser", GunAnimationData.INSPECT, false, 5);
        if (inspect == null || inspect.getBus("BARREL") == null || inspect.getBus("OPEN") == null) {
            helper.fail("missile launcher inspect data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void drillAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation cycle = GunAnimationData.forGun("gun_drill", GunAnimationData.CYCLE, false, 5);
        if (cycle == null || cycle.getBus("DEPLOY") == null || cycle.getBus("SPIN") == null
                || cycle.getBus("SPEED") == null) {
            helper.fail("drill cycle data changed");
            return;
        }
        BusAnimation equip = GunAnimationData.forGun("gun_drill", GunAnimationData.EQUIP, false, 5);
        if (equip == null || equip.getBus("EQUIP") == null) {
            helper.fail("drill equip data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chemthrowerAnimationDataUsesTheOriginalBus(GameTestHelper helper) {
        BusAnimation equip = GunAnimationData.forGun("gun_chemthrower", GunAnimationData.EQUIP, false, 5);
        if (equip == null || equip.getBus("EQUIP") == null
                || GunAnimationData.forGun("gun_chemthrower", GunAnimationData.CYCLE, false, 5) != null) {
            helper.fail("chemthrower animation data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void m2AnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation equip = GunAnimationData.forGun("gun_m2", GunAnimationData.EQUIP, false, 5);
        BusAnimation cycle = GunAnimationData.forGun("gun_m2", GunAnimationData.CYCLE, false, 5);
        if (equip == null || equip.getBus("EQUIP") == null
                || cycle == null || cycle.getBus("RECOIL") == null
                || GunAnimationData.forGun("gun_m2", GunAnimationData.RELOAD, false, 5) != null) {
            helper.fail("m2 animation data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void flaregunAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_flaregun", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("OPEN") == null || reload.getBus("SHELL") == null
                || reload.getBus("FLIP") == null) {
            helper.fail("flaregun reload data changed");
            return;
        }
        BusAnimation cycle = GunAnimationData.forGun("gun_flaregun", GunAnimationData.CYCLE, false, 5);
        if (cycle == null || cycle.getBus("HAMMER") == null || cycle.getBus("RECOIL") == null) {
            helper.fail("flaregun cycle data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mk108AnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_mk108", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("LIFT") == null || reload.getBus("LID") == null
                || reload.getBus("BELT") == null || reload.getBus("DRUM") == null) {
            helper.fail("mk108 reload data changed");
            return;
        }
        BusAnimation cycle = GunAnimationData.forGun("gun_mk108", GunAnimationData.CYCLE, false, 5);
        if (cycle == null || cycle.getBus("BARREL") == null || cycle.getBus("CYCLE") == null
                || cycle.getBus("SHELLS") == null) {
            helper.fail("mk108 cycle data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void amatAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_amat", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("MAG") == null || reload.getBus("LIFT") == null
                || reload.getBus("BOLT_TURN") == null || reload.getBus("BOLT_PULL") == null) {
            helper.fail("amat reload data changed");
            return;
        }
        BusAnimation inspect = GunAnimationData.forGun("gun_amat", GunAnimationData.INSPECT, false, 5);
        if (inspect == null || inspect.getBus("SCOPE_THROW") == null || inspect.getBus("SCOPE_SPIN") == null) {
            helper.fail("amat inspect data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bolterAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_bolter", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("TILT") == null || reload.getBus("MAG") == null) {
            helper.fail("bolter reload data changed");
            return;
        }
        BusAnimation cycle = GunAnimationData.forGun("gun_bolter", GunAnimationData.CYCLE, false, 5);
        if (cycle == null || cycle.getBus("RECOIL") == null) {
            helper.fail("bolter cycle data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void paMeleeAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation equip = GunAnimationData.forGun("gun_pa_melee", GunAnimationData.EQUIP, false, 5);
        BusAnimation cycle = GunAnimationData.forGun("gun_pa_melee", GunAnimationData.CYCLE, false, 5);
        BusAnimation alt = GunAnimationData.forGun("gun_pa_melee", GunAnimationData.ALT_CYCLE, false, 5);
        if (equip == null || equip.getBus("EQUIP") == null
                || cycle == null || cycle.getBus("SWINGRIGHT") == null || cycle.getBus("SWINGLEFT") == null
                || alt == null || alt.getBus("SWEEPTURN") == null || alt.getBus("SWEEPCUT") == null) {
            helper.fail("PA melee animation data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void debugGunAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_debug", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("RELOAD_CYLINDER") == null || reload.getBus("RELOAD_BULLETS") == null) {
            helper.fail("debug gun reload data changed");
            return;
        }
        BusAnimation cycle = GunAnimationData.forGun("gun_debug", GunAnimationData.CYCLE, false, 5);
        if (cycle == null || cycle.getBus("DRUM") == null || cycle.getBus("HAMMER") == null) {
            helper.fail("debug gun cycle data changed");
            return;
        }
        BusAnimation equip = GunAnimationData.forGun("gun_debug", GunAnimationData.EQUIP, false, 5);
        if (equip == null || equip.getBus("ROTATE") == null) {
            helper.fail("debug gun equip data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sexyBeltChainMatchesTheOriginalGeometry(GameTestHelper helper) {
        double[][] loaded = com.hbm.port.weapon.GunPartAnimation.shellChain(1D);
        double[][] unloaded = com.hbm.port.weapon.GunPartAnimation.shellChain(0D);
        if (loaded.length != 7
                || Math.abs(loaded[0][0] - 17D / 16D) > 1.0E-9D
                || Math.abs(loaded[0][1] + 26D / 16D) > 1.0E-9D
                || Math.abs(loaded[0][2] + 90D) > 1.0E-9D) {
            helper.fail("The belt must start at the original position and angle");
            return;
        }
        for (int i = 1; i < loaded.length; i++) {
            double dx = loaded[i][0] - loaded[i - 1][0];
            double dy = loaded[i][1] - loaded[i - 1][1];
            if (Math.abs(Math.sqrt(dx * dx + dy * dy)
                    - com.hbm.port.weapon.GunPartAnimation.SHELL_DISTANCE) > 1.0E-9D) {
                helper.fail("Shell " + i + " is not at the original distance");
                return;
            }
        }
        if (java.util.Arrays.equals(loaded[6], unloaded[6])) {
            helper.fail("Unloaded and loaded belts must differ");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void drillAnimationContinuesFromThePreviousState(GameTestHelper helper) {
        BusAnimation drill = GunAnimationData.drillAnimation(GunAnimationData.CYCLE, 0.5D, 0.5D, 180D);
        if (drill == null) {
            helper.fail("The drill animation is missing");
            return;
        }
        double[] spin = drill.getTimedTransformation("SPIN", 0);
        double[] deploy = drill.getTimedTransformation("DEPLOY", 0);
        if (spin == null || Math.abs(spin[0] - 180D) > 1.0E-6D
                || deploy == null || Math.abs(deploy[0] - 0.5D) > 1.0E-6D) {
            helper.fail("The drill must continue from the previous state: spin="
                    + (spin == null ? "null" : spin[0]) + " deploy=" + (deploy == null ? "null" : deploy[0]));
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void laserPistolAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_laser_pistol", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("LATCH") == null || reload.getBus("BATTERY") == null
                || reload.getBus("JOLT") == null || reload.getBus("LIFT") == null) {
            helper.fail("laser pistol reload data changed");
            return;
        }
        BusAnimation inspect = GunAnimationData.forGun("gun_laser_pistol_pew_pew", GunAnimationData.INSPECT, false, 5);
        if (inspect == null || inspect.getBus("SWIRL") == null) {
            helper.fail("laser pistol inspect data changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lasrifleAnimationDataUsesTheOriginalBuses(GameTestHelper helper) {
        BusAnimation reload = GunAnimationData.forGun("gun_lasrifle", GunAnimationData.RELOAD, false, 5);
        if (reload == null || reload.getBus("LEVER") == null || reload.getBus("MAG") == null
                || reload.getBus("EQUIP") == null) {
            helper.fail("lasrifle reload data changed");
            return;
        }
        BusAnimation cycle = GunAnimationData.forGun("gun_lasrifle", GunAnimationData.CYCLE, false, 5);
        if (cycle == null || cycle.getBus("RECOIL") == null) {
            helper.fail("lasrifle cycle data changed");
            return;
        }
        helper.succeed();
    }

    private AnimationBusGameTests() { }
}
