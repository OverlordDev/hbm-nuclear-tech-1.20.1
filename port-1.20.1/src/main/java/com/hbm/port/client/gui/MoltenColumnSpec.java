package com.hbm.port.client.gui;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure geometry of the original molten-stack column renderers:
 * {@code GUICrucible.drawStack}, {@code GUIMachineArcFurnaceLarge.drawStack} and the rotary
 * furnace output strip of {@code GUIMachineRotaryFurnace}. Server-safe (no client classes), so
 * the GameTests can pin every destination/UV rectangle and the exact loop arithmetic.
 */
public final class MoltenColumnSpec {
    public static final int CRUCIBLE_HEIGHT = 79;
    public static final int CRUCIBLE_BOTTOM_Y = 97;
    public static final int CRUCIBLE_WIDTH = 34;
    public static final int CRUCIBLE_U_NORMAL = 176;
    public static final int CRUCIBLE_U_ADDITIVE = 210;
    public static final int CRUCIBLE_V_BASE = 89;

    public static final int ARC_X = 152;
    public static final int ARC_BOTTOM_Y = 106;
    public static final int ARC_HEIGHT = 70;
    public static final int ARC_U = 208;
    public static final int ARC_WIDTH = 16;

    public static final int ROTARY_X = 98;
    public static final int ROTARY_BOTTOM_Y = 70;
    public static final int ROTARY_HEIGHT = 52;
    public static final int ROTARY_U = 176;
    public static final int ROTARY_V_BASE = 76;
    public static final int ROTARY_WIDTH = 16;

    /** Original additive second pass colour: white at 0.3 alpha over the tinted strip. */
    public static final float OVERLAY_ALPHA = 0.3F;

    /** One stack layer as the screens and the original loop see it. */
    public record Stack(int amount, boolean additive, int color) { }

    /** One textured strip: destination rectangle (absolute GUI pixels) and source UV. */
    public record Segment(int destX, int destY, int u, int v, int w, int h, int color) { }

    private MoltenColumnSpec() { }

    /**
     * {@code GUICrucible.drawStack}: cumulative height in a 79 px column, 34 px wide; additives
     * read the second texture column at u = 210 instead of 176. The original {@code continue}
     * runs before {@code lastQuant += sta.amount}, so a zero-height layer does not advance the
     * cumulative amount; that quirk is reproduced verbatim.
     */
    public static List<Segment> crucible(List<Stack> stacks, int capacity, int destX) {
        List<Segment> segments = new ArrayList<>();
        if (stacks == null || capacity <= 0) return segments;
        int lastHeight = 0;
        int lastQuant = 0;
        for (Stack stack : stacks) {
            int targetHeight = (lastQuant + stack.amount()) * CRUCIBLE_HEIGHT / capacity;
            if (lastHeight == targetHeight) continue;
            int u = CRUCIBLE_U_NORMAL + (stack.additive() ? CRUCIBLE_WIDTH : 0);
            segments.add(new Segment(destX, CRUCIBLE_BOTTOM_Y - targetHeight, u,
                    CRUCIBLE_V_BASE - targetHeight, CRUCIBLE_WIDTH, targetHeight - lastHeight, stack.color()));
            lastQuant += stack.amount();
            lastHeight = targetHeight;
        }
        return segments;
    }

    /** {@code GUIMachineArcFurnaceLarge.drawStack}: cumulative height in a 70 px column at (152, 106). */
    public static List<Segment> arc(List<Stack> stacks, int capacity) {
        List<Segment> segments = new ArrayList<>();
        if (stacks == null || capacity <= 0) return segments;
        int lastHeight = 0;
        int lastQuant = 0;
        for (Stack stack : stacks) {
            int targetHeight = (lastQuant + stack.amount()) * ARC_HEIGHT / capacity;
            if (lastHeight == targetHeight) continue;
            segments.add(new Segment(ARC_X, ARC_BOTTOM_Y - targetHeight, ARC_U, ARC_HEIGHT - targetHeight,
                    ARC_WIDTH, targetHeight - lastHeight, stack.color()));
            lastQuant += stack.amount();
            lastHeight = targetHeight;
        }
        return segments;
    }

    /** Rotary molten output: {@code amount = output.amount * 52 / maxOutput}, strip from the bottom of y=70. */
    public static Segment rotary(int outputAmount, int maxOutput, int color) {
        if (maxOutput <= 0) return null;
        int amount = outputAmount * ROTARY_HEIGHT / maxOutput;
        if (amount <= 0) return null;
        return new Segment(ROTARY_X, ROTARY_BOTTOM_Y - amount, ROTARY_U, ROTARY_V_BASE - amount,
                ROTARY_WIDTH, amount, color);
    }
}
