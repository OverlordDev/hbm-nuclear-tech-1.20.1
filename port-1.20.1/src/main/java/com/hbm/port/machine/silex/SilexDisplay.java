package com.hbm.port.machine.silex;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.fel.FelWavelength;
import java.awt.Color;

/**
 * Pure GUISILEX constants and helpers (server-safe): the 54 x 9 tank frame sprite at (7, 41)
 * with its two rows (118 when the tank fluid is PEROXIDE or converts to a SILEX recipe, else
 * 109), the wave frequency/colour and the original sine-wave point maths.
 */
public final class SilexDisplay {
    public static final int FRAME_X = 7;
    public static final int FRAME_Y = 41;
    public static final int FRAME_WIDTH = 54;
    public static final int FRAME_HEIGHT = 9;
    public static final int FRAME_U = 176;
    public static final int FRAME_V_ACCEPTED = 118;
    public static final int FRAME_V_PLAIN = 109;

    public static final int WAVE_X = 81;
    public static final int WAVE_Y = 46;
    public static final int WAVE_HEIGHT = 16;
    public static final int WAVE_WIDTH = 84;
    public static final float WAVE_RESOLUTION = 0.5F;
    public static final float WAVE_THICKNESS = 3F;
    public static final float WAVE_MULT = 1F;

    private SilexDisplay() { }

    /**
     * Original frame row condition:
     * {@code tank.getFill() > 0 && (tankType == PEROXIDE || fluidConversion.containsKey(type)
     * || SILEXRecipes.getOutput(fluid_icon of type) != null)}. The port's {@code fluidConversion}
     * entries are UF6/PUF6/DEATH and {@link SilexRecipes#isProcessableFluid} covers UF6/PUF6 and
     * the direct fluid-icon recipes DEATH/VITRIOL/REDMUD/FULLERENE.
     */
    public static boolean usesAcceptedFrame(HbmFluid fluid) {
        return fluid == HbmFluids.PEROXIDE || SilexRecipes.isProcessableFluid(fluid);
    }

    /** Row drawn at (7, 41), or -1 when the tank is empty and the original draws no frame. */
    public static int frameRow(int tankFill, HbmFluid fluid) {
        if (tankFill <= 0) return -1;
        return usesAcceptedFrame(fluid) ? FRAME_V_ACCEPTED : FRAME_V_PLAIN;
    }

    /** {@code 0.1F * 2^mode.ordinal()}. */
    public static float waveFrequency(FelWavelength mode) {
        return 0.1F * (float) Math.pow(2, mode.ordinal());
    }

    /** Original GUI wave colour: static mode colour, or HSB cycling for VISIBLE. */
    public static int waveColor(FelWavelength mode, long worldTime) {
        return mode != FelWavelength.VISIBLE ? mode.guiColor
                : Color.HSBtoRGB(worldTime / 50.0F, 0.5F, 1F) & 0xFFFFFF;
    }

    /** Original {@code offset = worldTime % (4 * PI / freq)}. */
    public static float waveOffset(FelWavelength mode, long worldTime) {
        float freq = waveFrequency(mode);
        return (float) (worldTime % (4D * Math.PI / freq));
    }

    /** Number of {@code GL_LINES} segments: {@code i = 1 .. samples - 1}, samples = width / resolution. */
    public static int waveSegments() {
        int samples = (int) (WAVE_WIDTH / WAVE_RESOLUTION);
        return Math.max(0, samples - 1);
    }

    /**
     * Endpoints of segment {@code i} (1-based, up to {@link #waveSegments()}) in GUI-local pixel
     * coordinates; returns {@code {x1, y1, x2, y2}}.
     */
    public static double[] waveSegment(FelWavelength mode, long worldTime, int i) {
        float freq = waveFrequency(mode);
        double offset = waveOffset(mode, worldTime);
        double scale = WAVE_HEIGHT / 2D;
        double currentX = offset + WAVE_X + i * WAVE_RESOLUTION;
        double nextX = offset + WAVE_X + (i + 1) * WAVE_RESOLUTION;
        double currentY = WAVE_Y + scale * Math.sin(freq * currentX);
        double nextY = WAVE_Y + scale * Math.sin(freq * nextX);
        return new double[]{currentX - offset, currentY, nextX - offset, nextY};
    }
}
