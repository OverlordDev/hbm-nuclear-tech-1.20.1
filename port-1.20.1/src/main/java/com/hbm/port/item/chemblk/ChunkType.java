package com.hbm.port.item.chemblk;

/**
 * Variants of the 1.7.10 metadata item {@code ModItems.chunk_ore}
 * ({@code ItemEnumMulti(EnumChunkType)}).
 *
 * <p>The port already flattened two variants as {@code chunk_<name>}:
 * {@code chunk_cryolite} (HbmPort) and {@code chunk_malachite} (stones slice).
 * This slice registers the remaining three the same way and never re-registers
 * those two. Sprite for each variant is the original {@code chunk_ore.<name>.png}.</p>
 */
public enum ChunkType {
    RARE("chunk_rare", 0, false),
    MALACHITE("chunk_malachite", 1, true),
    CRYOLITE("chunk_cryolite", 2, true),
    MOONSTONE("chunk_moonstone", 3, false),
    ILMENITE("chunk_ilmenite", 4, false);

    private final String id;
    private final int meta;
    private final boolean existing;

    ChunkType(String id, int meta, boolean existing) {
        this.id = id;
        this.meta = meta;
        this.existing = existing;
    }

    public String id() { return id; }

    /** Port sprite below {@code textures/item}; identical to the port id for this family. */
    public String texture() { return id; }

    /** Original {@code EnumChunkType} ordinal (the 1.7.10 metadata value). */
    public int meta() { return meta; }

    /** True for variants already registered elsewhere ({@code chunk_malachite}, {@code chunk_cryolite}). */
    public boolean existing() { return existing; }

    /** Original lang suffix, e.g. {@code ilmenite} in {@code item.chunk_ore.ilmenite.name}. */
    public String langName() { return name().toLowerCase(java.util.Locale.ROOT); }
}
