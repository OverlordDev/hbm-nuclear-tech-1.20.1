package com.hbm.port.material.parts2;

/**
 * Bolt materials of the 1.7.10 autogen item {@code ModItems.bolt} ({@code ItemAutogen(MaterialShapes.BOLT)}).
 *
 * <p>Only materials that are both ported and had {@code MaterialShapes.BOLT} in their
 * {@code NTMMaterial.autogen} set are listed: steel, lead and tungsten. The port registers one item per
 * material ({@code bolt_steel}, {@code bolt_lead}, {@code bolt_tungsten}) instead of the single metadata
 * item, following the {@code <shape>_<material>} naming of the existing parts chain. Colours are the
 * original {@code solidColorLight}, {@code solidColorDark} and {@code moltenColor} values from {@code Mats};
 * the greyscale {@code bolt.png} is multiplied by {@code moltenColor}, exactly the value
 * {@code ItemAutogen.getColorFromItemStack} returned for the generated icon.</p>
 */
public enum BoltMaterial {
    TUNGSTEN("bolt_tungsten", "tungsten", 0x868686, 0x000000, 0x977474),
    LEAD("bolt_lead", "lead", 0xA6A6B2, 0x03030F, 0x646470),
    STEEL("bolt_steel", "steel", 0xAFAFAF, 0x0F0F0F, 0x4A4A4A);

    private final String id;
    private final String tagName;
    private final int solidColorLight;
    private final int solidColorDark;
    private final int moltenColor;

    BoltMaterial(String id, String tagName, int solidColorLight, int solidColorDark, int moltenColor) {
        this.id = id;
        this.tagName = tagName;
        this.solidColorLight = solidColorLight;
        this.solidColorDark = solidColorDark;
        this.moltenColor = moltenColor;
    }

    /** Port item id, e.g. {@code bolt_steel}. */
    public String id() { return id; }

    /** Original ore dictionary suffix ({@code boltSteel}), lower cased for the Forge tag. */
    public String tagName() { return tagName; }

    public int solidColorLight() { return solidColorLight; }
    public int solidColorDark() { return solidColorDark; }
    public int moltenColor() { return moltenColor; }
}
