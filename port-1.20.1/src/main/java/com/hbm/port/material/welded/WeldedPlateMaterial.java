package com.hbm.port.material.welded;

/**
 * Materials of the 1.7.10 autogen item {@code ModItems.plate_welded}
 * ({@code ItemAutogen(MaterialShapes.WELDEDPLATE)}).
 *
 * <p>The original shape name is {@code plateSextuple}, so the ore dictionary entries were
 * {@code plateSextupleIron}, {@code plateSextupleAluminum}, and so on. One port item per material
 * that is both ported and had {@code MaterialShapes.WELDEDPLATE} in its autogen set: iron,
 * titanium, copper, tungsten, aluminium and steel. Zirconium, TC alloy, CD alloy, CMB and
 * osmiridium also had the shape in 1.7.10 but none of their cast plate inputs are ported, so they
 * are deliberately absent. Gold and lead had cast plates but no welded plate shape at all.</p>
 *
 * <p>Colours are the original {@code Mats} values. {@code ItemAutogen.getColorFromItemStack}
 * multiplies the shared greyscale {@code plate_welded.png} by {@code moltenColor}; that is the
 * single tint the port applies.</p>
 */
public enum WeldedPlateMaterial {
    IRON("plate_welded_iron", "iron", 0xFFA259),
    TITANIUM("plate_welded_titanium", "titanium", 0xA99E79),
    COPPER("plate_welded_copper", "copper", 0xC18336),
    TUNGSTEN("plate_welded_tungsten", "tungsten", 0x977474),
    ALUMINIUM("plate_welded_aluminium", "aluminum", 0xD0B8EB),
    STEEL("plate_welded_steel", "steel", 0x4A4A4A);

    private final String id;
    private final String tagName;
    private final int moltenColor;

    WeldedPlateMaterial(String id, String tagName, int moltenColor) {
        this.id = id;
        this.tagName = tagName;
        this.moltenColor = moltenColor;
    }

    /** Port item id, e.g. {@code plate_welded_steel}. */
    public String id() { return id; }

    /** Original ore dictionary suffix naturalised for the Forge tag path, e.g. {@code aluminum}. */
    public String tagName() { return tagName; }

    /** Original {@code Mats} molten colour, used by {@code ItemAutogen}. */
    public int moltenColor() { return moltenColor; }

    /** Original {@code hbmmat.<name>} translation suffix. */
    public String langMaterial() { return tagName; }
}
