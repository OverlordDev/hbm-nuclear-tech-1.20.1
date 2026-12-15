package com.hbm.port.item.partsauto;

/**
 * Variants of the 1.7.10 metadata item {@code ModItems.part_generic}
 * ({@code ItemGenericPart}, {@code EnumPartType}).
 *
 * <p>The original packed seven parts into one item: three pistons, the low-density and
 * heavy-duty rocketry elements, the polarized lens and the alclad sheeting. Each variant had
 * its own sprite ({@code texName} in {@code ItemGenericPart}) and its own lang key
 * {@code item.part_generic.<enum name lower cased>.name}. The port follows its per-variant
 * convention: one plain item {@code part_generic_<enum name>} per variant, sharing the
 * byte-identical original sprite, stack size 64 as in the original. The {@code meta} values
 * are the original enum ordinals (the creative-tab {@code getOrder()} only reorders them).</p>
 */
public enum GenericPartType {
    PISTON_PNEUMATIC("part_generic_piston_pneumatic", "piston_pneumatic", 0),
    PISTON_HYDRAULIC("part_generic_piston_hydraulic", "piston_hydraulic", 1),
    PISTON_ELECTRIC("part_generic_piston_electric", "piston_electric", 2),
    LDE("part_generic_lde", "low_density_element", 3),
    HDE("part_generic_hde", "heavy_duty_element", 4),
    GLASS_POLARIZED("part_generic_glass_polarized", "glass_polarized", 5),
    ALCLAD("part_generic_alclad", "plate_alclad_generic", 6);

    private final String id;
    private final String texture;
    private final int meta;

    GenericPartType(String id, String texture, int meta) {
        this.id = id;
        this.texture = texture;
        this.meta = meta;
    }

    /** Port item id, e.g. {@code part_generic_lde}. */
    public String id() { return id; }

    /** Original sprite below {@code textures/items}, e.g. {@code low_density_element}. */
    public String texture() { return texture; }

    /** Original {@code EnumPartType} ordinal (the 1.7.10 metadata value). */
    public int meta() { return meta; }

    /** Original lang suffix, e.g. {@code lde} in {@code item.part_generic.lde.name}. */
    public String langName() { return name().toLowerCase(java.util.Locale.ROOT); }
}
