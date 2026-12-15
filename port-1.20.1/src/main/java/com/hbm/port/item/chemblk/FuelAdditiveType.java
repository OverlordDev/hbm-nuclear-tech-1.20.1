package com.hbm.port.item.chemblk;

/**
 * Variants of the 1.7.10 metadata item {@code ModItems.fuel_additive}
 * ({@code ItemEnumMulti(EnumFuelAdditive)}), flattened to
 * {@code fuel_additive_<enum name lower cased>}. Sprite for each variant is the
 * original {@code fuel_additive.<name>.png}. Metadata 0 ({@code ANTIKNOCK}) is
 * the solid the original mixer recipes consume for the three leaded fuels.
 */
public enum FuelAdditiveType {
    ANTIKNOCK("fuel_additive_antiknock", 0),
    DEICER("fuel_additive_deicer", 1);

    private final String id;
    private final int meta;

    FuelAdditiveType(String id, int meta) {
        this.id = id;
        this.meta = meta;
    }

    public String id() { return id; }

    /** Port sprite below {@code textures/item}; identical to the port id for this family. */
    public String texture() { return id; }

    /** Original {@code EnumFuelAdditive} ordinal (the 1.7.10 metadata value). */
    public int meta() { return meta; }

    /** Original lang suffix, e.g. {@code antiknock} in {@code item.fuel_additive.antiknock.name}. */
    public String langName() { return name().toLowerCase(java.util.Locale.ROOT); }
}
