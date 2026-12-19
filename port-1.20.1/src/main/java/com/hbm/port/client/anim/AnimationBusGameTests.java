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

    private AnimationBusGameTests() { }
}
