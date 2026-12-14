package com.hbm.port.machine.excavator;

/**
 * Port of {@code ItemDrillbit.EnumDrillType}: speed multiplier, required bedrock-ore tier, fortune
 * level, vein-miner and silk-touch capability. The values are verbatim, including the fact that
 * every diamond-tipped variant is faster only through its higher fortune and does not change the
 * speed or tier of its base type.
 */
public enum DrillType {
    STEEL("steel", 1.0D, 1, 0, false, false),
    STEEL_DIAMOND("steel_diamond", 1.0D, 1, 2, false, true),
    HSS("hss", 1.2D, 2, 0, true, false),
    HSS_DIAMOND("hss_diamond", 1.2D, 2, 3, true, true),
    DESH("desh", 1.5D, 3, 1, true, true),
    DESH_DIAMOND("desh_diamond", 1.5D, 3, 4, true, true),
    TCALLOY("tcalloy", 2.0D, 4, 1, true, true),
    TCALLOY_DIAMOND("tcalloy_diamond", 2.0D, 4, 4, true, true),
    FERRO("ferro", 2.5D, 5, 1, true, true),
    FERRO_DIAMOND("ferro_diamond", 2.5D, 5, 4, true, true);

    public final String id;
    public final double speed;
    public final int tier;
    public final int fortune;
    public final boolean vein;
    public final boolean silk;

    DrillType(String id, double speed, int tier, int fortune, boolean vein, boolean silk) {
        this.id = id;
        this.speed = speed;
        this.tier = tier;
        this.fortune = fortune;
        this.vein = vein;
        this.silk = silk;
    }

    /** {@code EnumUtil.grabEnumSafely}: the original clamps an out-of-range damage value. */
    public static DrillType byOrdinal(int ordinal) {
        DrillType[] values = values();
        return values[Math.max(0, Math.min(ordinal, values.length - 1))];
    }
}
