package com.hbm.port.item.chemblk;

/**
 * Variants of the 1.7.10 metadata item {@code ModItems.oil_tar}
 * ({@code ItemEnumMulti(EnumTarType)}).
 *
 * <p>Metadata 0 ({@code CRUDE}) already exists port-side as {@code hbm:oil_tar}
 * (oil slice, texture {@code oil_tar_crude}); the other five variants flatten to
 * {@code oil_tar_<enum name lower cased>}, following the {@code battery_pack}
 * precedent. {@code ANY_TAR.any()} in the original is exactly the first four
 * variants (crude, coal, crack, wood ore-dict keys); wax and paraffin are only
 * ever named specifically (solidifier, crystallizer, dye entries).</p>
 */
public enum TarType {
    CRUDE("oil_tar", "oil_tar_crude", 0, true),
    CRACK("oil_tar_crack", "oil_tar_crack", 1, false),
    COAL("oil_tar_coal", "oil_tar_coal", 2, false),
    WOOD("oil_tar_wood", "oil_tar_wood", 3, false),
    WAX("oil_tar_wax", "oil_tar_wax", 4, false),
    PARAFFIN("oil_tar_paraffin", "oil_tar_paraffin", 5, false);

    private final String id;
    private final String texture;
    private final int meta;
    private final boolean existing;

    TarType(String id, String texture, int meta, boolean existing) {
        this.id = id;
        this.texture = texture;
        this.meta = meta;
        this.existing = existing;
    }

    public String id() { return id; }

    /** Port sprite below {@code textures/item} (original {@code oil_tar.<name>.png}). */
    public String texture() { return texture; }

    /** Original {@code EnumTarType} ordinal (the 1.7.10 metadata value). */
    public int meta() { return meta; }

    /** True for {@code CRUDE}, already registered by the oil slice as {@code hbm:oil_tar}. */
    public boolean existing() { return existing; }

    /** True for the four variants of the original {@code ANY_TAR.any()} group. */
    public boolean inAnyTar() { return meta <= 3; }

    /** Original lang suffix, e.g. {@code crack} in {@code item.oil_tar.crack.name}. */
    public String langName() { return name().toLowerCase(java.util.Locale.ROOT); }
}
