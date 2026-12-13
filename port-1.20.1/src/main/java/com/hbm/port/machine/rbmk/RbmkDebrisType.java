package com.hbm.port.machine.rbmk;

/**
 * Port of {@code EntityRBMKDebris.DebrisType}. Ordinals, entity sizes and lifetimes are the
 * original table. {@code LID} is kept because the meltdown arithmetic still references it, even
 * though stage 1 has no removable lid and therefore never spawns one.
 */
public enum RbmkDebrisType {
    BLANK(0.5F, 0.5F, 3 * 60 * 20),
    ELEMENT(1F, 1F, 3 * 60 * 20),
    FUEL(0.25F, 0.25F, 10 * 60 * 20),
    ROD(0.75F, 0.5F, 60 * 20),
    GRAPHITE(0.25F, 0.25F, 15 * 60 * 20),
    LID(1F, 0.5F, 30 * 20);

    public final float width;
    public final float height;
    public final int lifetime;

    RbmkDebrisType(float width, float height, int lifetime) {
        this.width = width;
        this.height = height;
        this.lifetime = lifetime;
    }
}
