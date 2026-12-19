package com.hbm.port.weapon;

/**
 * Port of {@code com.hbm.items.weapon.sedna.Crosshair}: the sprite rectangle of each crosshair
 * inside {@code textures/misc/overlay_misc.png}. The values are copied verbatim.
 */
public enum Crosshair {
    NONE(0, 0, 0),
    CROSS(1, 55, 16),
    CIRCLE(19, 55, 16),
    SEMI(37, 55, 16),
    KRUCK(55, 55, 16),
    DUAL(1, 73, 16),
    SPLIT(19, 73, 16),
    CLASSIC(37, 73, 16),
    BOX(55, 73, 16),

    L_CROSS(0, 90, 32),
    L_KRUCK(32, 90, 32),
    L_CLASSIC(64, 90, 32),
    L_CIRCLE(96, 90, 32),
    L_SPLIT(0, 122, 32),
    L_ARROWS(32, 122, 32),
    L_BOX(64, 122, 32),
    L_CIRCUMFLEX(96, 122, 32),
    L_RAD(0, 154, 32),
    L_MODERN(32, 154, 32),
    L_BOX_OUTLINE(64, 154, 32);

    public final int x;
    public final int y;
    public final int size;

    Crosshair(int x, int y, int size) {
        this.x = x;
        this.y = y;
        this.size = size;
    }

    /** The configured name ({@code GunConfig.getCrosshair}), or {@link #NONE} when unknown. */
    public static Crosshair byName(String name) {
        if (name == null) return NONE;
        try {
            return valueOf(name);
        } catch (IllegalArgumentException e) {
            return NONE;
        }
    }
}
