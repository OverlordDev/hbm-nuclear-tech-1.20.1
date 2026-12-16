package com.hbm.port.pollution;

import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.config.HbmConfig;

/**
 * The smog-fog numbers of the original {@code ModEventHandlerRenderer}: the client keeps the
 * soot of the local player's 64 x 64 cell (synced by the perma-sync packet into
 * {@link PollutionSyncNetwork}) and eases {@code renderSoot} toward it by {@code 0.05} per tick.
 * Above {@code RadiationConfig.sootFogThreshold} the fog far plane becomes
 * {@code far / (1 + excess * 5 / sootFogDivisor)} and the fog color lerps toward {@code 0.15}
 * grey by {@code min(excess / sootFogDivisor, 1)}.
 *
 * <p>The original also blended the biome fog color first ({@code getFogBlendColor}, the
 * radiation-fog blend system); that system is not ported, so only the soot tint is applied here.
 * The state is common code so the math is testable on the server; only
 * {@link PollutionFogClient} touches client events.</p>
 */
public final class PollutionFog {
    /** {@code ModEventHandlerRenderer.worldTick}'s easing step. */
    public static final float STEP = 0.05F;
    /** {@code tintFog}'s grey target channel. */
    public static final float COLOR = 0.15F;

    /** {@code PermaSyncHandler.pollution}: the four synced cell values, in enum order. */
    public static final float[] SYNCED = new float[PollutionType.values().length];

    private static float renderSoot;

    private PollutionFog() { }

    public static void setSynced(float[] values) {
        System.arraycopy(values, 0, SYNCED, 0, Math.min(values.length, SYNCED.length));
    }

    public static float syncedSoot() {
        return SYNCED[PollutionType.SOOT.ordinal()];
    }

    public static float renderSoot() {
        return renderSoot;
    }

    public static void setRenderSoot(float value) {
        renderSoot = value;
    }

    /** One {@code worldTick} step: snap when within {@link #STEP}, else move by it. */
    public static float stepToward(float target) {
        if (!HbmConfig.enableSootFog()) return renderSoot;
        if (Math.abs(renderSoot - target) < STEP) {
            renderSoot = target;
        } else if (renderSoot < target) {
            renderSoot += STEP;
        } else if (renderSoot > target) {
            renderSoot -= STEP;
        }
        return renderSoot;
    }

    /** {@code renderSoot - sootFogThreshold}; negative means clear air. */
    public static float excess() {
        return (float) (renderSoot - HbmConfig.sootFogThreshold());
    }

    /** Whether the original fog handlers would act: excess soot and the fog toggle on. */
    public static boolean active() {
        return HbmConfig.enableSootFog() && excess() > 0F;
    }

    /** {@code thickenFog}: {@code far / (1 + excess * 5 / divisor)}. */
    public static float fogDistance(float farPlaneDistance, float excess) {
        return farPlaneDistance / (1F + excess * 5F / (float) HbmConfig.sootFogDivisor());
    }

    /** {@code tintFog} interpolation factor: {@code min(excess / divisor, 1)}. */
    public static float tintInterp(float excess) {
        return Math.min(excess / (float) HbmConfig.sootFogDivisor(), 1F);
    }

    /** {@code tintFog} per channel: {@code channel * (1 - interp) + 0.15 * interp}. */
    public static float tinted(float channel, float excess) {
        float interp = tintInterp(excess);
        return channel * (1F - interp) + COLOR * interp;
    }
}
