package com.hbm.port.item.exotic;

/**
 * Exotic materials of the 1.7.10 autogen items {@code ModItems.wire_fine},
 * {@code ModItems.wire_dense}, {@code ModItems.plate_cast} and {@code ModItems.plate_welded}
 * that the earlier parts slices deliberately left out because their items were not ported yet.
 *
 * <p>Shape membership is the original {@code Mats} autogen set ({@code MaterialShapes.WIRE} =
 * wireFine, {@code DENSEWIRE} = wireDense, {@code CASTPLATE} = plateTriple,
 * {@code WELDEDPLATE} = plateSextuple); one port item per material and shape follows the
 * existing {@code <shape>_<material>} convention, with the material stem used by the already
 * ported ingot/plate/powder items of that material (e.g. {@code magnetized_tungsten},
 * {@code dura_steel}, {@code combine_steel}). Colours are the original {@code Mats} palette:
 * solid light/dark (the baked remap) and molten (the runtime tint), exactly as in
 * {@code com.hbm.port.material.parts.WireMaterial}.</p>
 *
 * <p>The commented-out {@code MAT_ALLOY} (AdvancedAlloy) has no active {@code Mats} entry, no
 * ore dictionary frame and no autogen registration in 1.7.10, so no alloy wire or plate is
 * listed here; strontium likewise has none of these four shapes in its autogen set.</p>
 */
public enum ExoticMaterial {
    CARBON("carbon", "carbon", "carbon", 0x363636, 0x030303, 0x404040, true, false, false, false, "wire_carbon"),
    SCHRABIDIUM("schrabidium", "schrabidium", "schrabidium", 0x32FFFF, 0x005C5C, 0x32FFFF, true, true, true, false, "wire_schrabidium"),
    SCHRABIDATE("schrabidate", "schrabidate", "schrabidate", 0x77C0D7, 0x39005E, 0x6589B4, false, true, true, false, null),
    NEODYMIUM("neodymium", "neodymium", "neodymium", 0xE6E6B6, 0x1C1C00, 0x8F8F5F, false, true, false, false, null),
    NIOBIUM("niobium", "niobium", "niobium", 0xB76EC9, 0x2F2D42, 0xD576B1, false, true, false, false, null),
    ZIRCONIUM("zirconium", "zirconium", "zirconium", 0xE3DCBE, 0x3E3719, 0xADA688, true, false, true, true, null),
    OSMIRIDIUM("osmiridium", "osmiridium", "osmiridium", 0xDBE3EF, 0x7891BE, 0xACBDD9, false, false, true, true, null),
    DURA_STEEL("dura_steel", "durasteel", "durasteel", 0x82A59C, 0x06281E, 0x42665C, false, false, true, false, null),
    DESH("desh", "desh", "workersalloy", 0xFF6D6D, 0x720000, 0xF22929, false, false, true, false, null),
    STARMETAL("starmetal", "starmetal", "starmetal", 0xCCCCEA, 0x11111A, 0xA5A5D3, false, true, true, false, null),
    FERROURANIUM("ferrouranium", "ferrouranium", "ferrouranium", 0xB7B7C9, 0x101022, 0x6B6B8B, false, false, true, false, null),
    TCALLOY("tcalloy", "tcalloy", "tcalloy", 0xD4D6D6, 0x323D3D, 0x9CA6A6, false, false, true, true, null),
    CDALLOY("cdalloy", "cdalloy", "cdalloy", 0xF7DF8F, 0x604308, 0xFBD368, false, false, true, true, null),
    BISMUTH_BRONZE("bismuth_bronze", "bismuthbronze", "bismuthbronze", 0xE19A69, 0x485353, 0x987D65, false, false, true, false, null),
    ARSENIC_BRONZE("arsenic_bronze", "arsenicbronze", "arsenicbronze", 0xDB9462, 0x203331, 0x77644D, false, false, true, false, null),
    BSCCO("bscco", "bscco", "bscco", 0x767BF1, 0x000000, 0x5E62C0, false, true, false, false, null),
    MAGNETIZED_TUNGSTEN("magnetized_tungsten", "magnetizedtungsten", "magnetizedtungsten", 0x22A2A2, 0x0F0F0F, 0x22A2A2, true, true, false, false, "wire_magnetized_tungsten"),
    COMBINE_STEEL("combine_steel", "cmbsteel", "cmbsteel", 0x6F6FB4, 0x000011, 0x6F6FB4, false, false, true, true, null),
    DINEUTRONIUM("dineutronium", "dineutronium", "dineutronium", 0x7582B9, 0x16000E, 0x455289, false, true, false, false, null),
    WEAPONSTEEL("weaponsteel", "weaponsteel", "weaponsteel", 0xA0A0A0, 0x000000, 0x808080, false, false, true, false, null),
    SATURNITE("saturnite", "saturnite", "saturnite", 0x3AC4DA, 0x09282C, 0x30A4B7, false, false, true, false, null);

    private final String stem;
    private final String tagName;
    private final String langMaterial;
    private final int solidColorLight;
    private final int solidColorDark;
    private final int moltenColor;
    private final boolean fine;
    private final boolean dense;
    private final boolean cast;
    private final boolean welded;
    private final String fineOverride;

    ExoticMaterial(String stem, String tagName, String langMaterial, int light, int dark, int molten,
                   boolean fine, boolean dense, boolean cast, boolean welded, String fineOverride) {
        this.stem = stem;
        this.tagName = tagName;
        this.langMaterial = langMaterial;
        this.solidColorLight = light;
        this.solidColorDark = dark;
        this.moltenColor = molten;
        this.fine = fine;
        this.dense = dense;
        this.cast = cast;
        this.welded = welded;
        this.fineOverride = fineOverride;
    }

    /** Port material stem used in item ids, e.g. {@code magnetized_tungsten}. */
    public String stem() { return stem; }

    /** Original ore dictionary suffix, lower cased for the Forge tag (Desh follows the port's {@code ingots/desh} tag). */
    public String tagName() { return tagName; }

    /** Original {@code hbmmat.<name>} translation suffix. */
    public String langMaterial() { return langMaterial; }

    public int solidColorLight() { return solidColorLight; }
    public int solidColorDark() { return solidColorDark; }
    public int moltenColor() { return moltenColor; }
    public boolean fine() { return fine; }
    public boolean dense() { return dense; }
    public boolean cast() { return cast; }
    public boolean welded() { return welded; }

    /** Shipped 1.7.10 fine-wire override texture, or {@code null} for a generated sprite. */
    public String fineOverride() { return fineOverride; }

    /** Texture path below {@code hbm:textures/item/} for the fine wire, or {@code null} without one. */
    public String fineTexture() { return !fine ? null : fineOverride != null ? fineOverride : "wire_fine_" + stem; }

    /** Generated fine sprites carry the molten tint; shipped overrides stay white. */
    public boolean fineTinted() { return fine && fineOverride == null; }

    /** Dense wires were always generated sprites, so they always carry the molten tint. */
    public boolean denseTinted() { return dense; }

    public String fineId() { return fine ? "wire_fine_" + stem : null; }
    public String denseId() { return dense ? "wire_dense_" + stem : null; }
    public String castId() { return cast ? "plate_cast_" + stem : null; }
    public String weldedId() { return welded ? "plate_welded_" + stem : null; }
}
