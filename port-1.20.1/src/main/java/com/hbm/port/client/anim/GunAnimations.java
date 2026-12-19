package com.hbm.port.client.anim;

import java.util.Arrays;

/**
 * Port of {@code com.hbm.render.anim.HbmAnimations}, the client-side animation rails.
 *
 * <p>The original kept nine hotbar slots with eight parallel rails each and matched an animation
 * to the held item by its unlocalized name; the port keeps the same layout and keys animations by
 * the item's registry id. The 1.7.10 packet that started the animations is unnecessary here
 * because the gun state machine lives in the synced item NBT, so the client can start an
 * animation when it observes a state transition.</p>
 *
 * <p>Only the data side lives here: {@link #getTransformation} returns the 15 values of one bus,
 * and the renderer converts them into {@code PoseStack} operations.</p>
 */
public final class GunAnimations {
    public static final int SLOTS = 9;
    public static final int RAILS = 8;

    /** Default transform of an absent bus: no position/rotation/offset, unit scale, XYZ order. */
    public static final double[] DEFAULT = {0, 0, 0, 0, 0, 0, 1, 1, 1, 0, 0, 0, 0, 1, 2};

    public static final class Animation {
        public final String key;
        public final long startMillis;
        public final BusAnimation animation;
        public final boolean holdLastFrame;

        public Animation(String key, long startMillis, BusAnimation animation, boolean holdLastFrame) {
            this.key = key;
            this.startMillis = startMillis;
            this.animation = animation;
            this.holdLastFrame = holdLastFrame;
        }

        public int millis(long now) {
            return (int) (now - this.startMillis);
        }

        public boolean finished(long now) {
            return !this.holdLastFrame && millis(now) > this.animation.getDuration();
        }
    }

    private static final Animation[][] HOTBAR = new Animation[SLOTS][RAILS];

    public static void start(int slot, int rail, String key, BusAnimation animation, boolean holdLastFrame, long now) {
        if (slot < 0 || slot >= SLOTS || rail < 0 || rail >= RAILS) return;
        HOTBAR[slot][rail] = new Animation(key, now, animation, holdLastFrame);
    }

    /** The animation of one rail, or null when none is running or the item changed. */
    public static Animation get(int slot, int rail, String itemKey, long now) {
        if (slot < 0 || slot >= SLOTS || rail < 0 || rail >= RAILS) return null;
        Animation animation = HOTBAR[slot][rail];
        if (animation == null) return null;
        if (!animation.key.equals(itemKey) || animation.finished(now)) {
            HOTBAR[slot][rail] = null;
            return null;
        }
        return animation;
    }

    /** The 15 values of one bus at the current time, or {@link #DEFAULT} when it is absent. */
    public static double[] getTransformation(String bus, int slot, int rail, String itemKey, long now) {
        Animation animation = get(slot, rail, itemKey, now);
        if (animation == null) return Arrays.copyOf(DEFAULT, DEFAULT.length);
        double[] transform = animation.animation.getTimedTransformation(bus, animation.millis(now));
        return transform == null ? Arrays.copyOf(DEFAULT, DEFAULT.length) : transform;
    }

    public static void clear() {
        for (Animation[] slot : HOTBAR) Arrays.fill(slot, null);
    }

    private GunAnimations() { }
}
