package com.hbm.port.material.parts2;

/**
 * Cast plate materials of the 1.7.10 autogen item {@code ModItems.plate_cast}
 * ({@code ItemAutogen(MaterialShapes.CASTPLATE)}).
 *
 * <p>The original shape is the triple plate ({@code MaterialShapes.CASTPLATE.name()} is
 * {@code plateTriple}). One port item per material that is both ported and had
 * {@code MaterialShapes.CASTPLATE} in its autogen set: iron, gold, titanium, copper, tungsten,
 * aluminium, lead and steel. Bismuth is deliberately absent: {@code Mats.MAT_BISMUTH} has no
 * {@code CASTPLATE} entry even though {@code ModItems.plate_cast} ships an unused
 * {@code plate_cast_bismuth} texture override.</p>
 *
 * <p>{@code tagName} is the original ore dictionary suffix, lower cased for the Forge tag. Aluminium keeps
 * the original {@code Aluminum} spelling on the tag path, as do the existing port tags. Colours are the
 * original {@code Mats} palette; the greyscale {@code plate_cast.png} is tinted with {@code moltenColor}.</p>
 */
public enum CastPlateMaterial {
    IRON("plate_cast_iron", "iron", 0xFFFFFF, 0x353535, 0xFFA259),
    GOLD("plate_cast_gold", "gold", 0xFFFF8B, 0xC26E00, 0xE8D754),
    TITANIUM("plate_cast_titanium", "titanium", 0xF7F3F2, 0x4F4C4B, 0xA99E79),
    COPPER("plate_cast_copper", "copper", 0xFDCA88, 0x601E0D, 0xC18336),
    TUNGSTEN("plate_cast_tungsten", "tungsten", 0x868686, 0x000000, 0x977474),
    ALUMINIUM("plate_cast_aluminium", "aluminum", 0xFFFFFF, 0x344550, 0xD0B8EB),
    LEAD("plate_cast_lead", "lead", 0xA6A6B2, 0x03030F, 0x646470),
    STEEL("plate_cast_steel", "steel", 0xAFAFAF, 0x0F0F0F, 0x4A4A4A);

    private final String id;
    private final String tagName;
    private final int solidColorLight;
    private final int solidColorDark;
    private final int moltenColor;

    CastPlateMaterial(String id, String tagName, int solidColorLight, int solidColorDark, int moltenColor) {
        this.id = id;
        this.tagName = tagName;
        this.solidColorLight = solidColorLight;
        this.solidColorDark = solidColorDark;
        this.moltenColor = moltenColor;
    }

    /** Port item id, e.g. {@code plate_cast_steel}. */
    public String id() { return id; }

    /** Original ore dictionary suffix ({@code plateTripleSteel}), lower cased for the Forge tag. */
    public String tagName() { return tagName; }

    public int solidColorLight() { return solidColorLight; }
    public int solidColorDark() { return solidColorDark; }
    public int moltenColor() { return moltenColor; }
}
