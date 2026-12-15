package com.hbm.port.item.chemblk;

/**
 * Variants of the 1.7.10 metadata item {@code ModItems.bacteria}
 * ({@code ItemEnumMulti(EnumBacteriaType)}), flattened to
 * {@code bacteria_<enum name lower cased>} following the {@code part_generic}
 * precedent. Sprite for each variant is the original {@code bacteria.<name>.png}.
 */
public enum BacteriaType {
    AGAR("bacteria_agar", 0),
    ANTHRAX_INERT("bacteria_anthrax_inert", 1),
    ANTHRAX_DEAD("bacteria_anthrax_dead", 2),
    ANTHRAX_MUTATED("bacteria_anthrax_mutated", 3);

    private final String id;
    private final int meta;

    BacteriaType(String id, int meta) {
        this.id = id;
        this.meta = meta;
    }

    public String id() { return id; }

    /** Port sprite below {@code textures/item}; identical to the port id for this family. */
    public String texture() { return id; }

    /** Original {@code EnumBacteriaType} ordinal (the 1.7.10 metadata value). */
    public int meta() { return meta; }

    /** Original lang suffix, e.g. {@code anthrax_inert} in {@code item.bacteria.anthrax_inert.name}. */
    public String langName() { return name().toLowerCase(java.util.Locale.ROOT); }
}
