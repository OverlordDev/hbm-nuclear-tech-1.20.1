package com.hbm.port.material.parts;

/**
 * Wire materials of the 1.7.10 autogen items {@code ModItems.wire_fine} and {@code ModItems.wire_dense}.
 *
 * <p>Only materials that are both ported and had {@code MaterialShapes.WIRE} or
 * {@code MaterialShapes.DENSEWIRE} in their {@code NTMMaterial.autogen} set are listed, so the port gets
 * one item per material ({@code wire_fine_copper} ... {@code wire_dense_titanium}) instead of a single
 * metadata item. {@code tagName} is the original ore dictionary suffix ({@code Mingrade} for red copper,
 * {@code Aluminum} for aluminium), lower cased to fit the Forge tag layout.</p>
 *
 * <p>Colours are the original {@code solidColorLight}, {@code solidColorDark} and {@code moltenColor}
 * values from {@code Mats}. 1.7.10 built the sprite with
 * {@code RGBMutatorInterpolatedComponentRemap(0xFFFFFF, 0x505050, solidColorLight, solidColorDark)} and
 * then multiplied it by {@code moltenColor} in {@code ItemAutogen.getColorFromItemStack}. A single 1.20.1
 * {@code ItemColor} cannot express the two tone remap, so the remapped sprites are baked once (see
 * {@code merge/parts/generate_parts_assets.py}) and the molten colour is applied at runtime, which
 * reproduces the original pipeline exactly. Override sprites shipped with 1.7.10 (copper, red copper,
 * aluminium, tungsten) are copied verbatim and stay untinted, as they did in {@code ItemAutogen}.</p>
 */
public enum WireMaterial {
    COPPER("copper", "copper", 0xFDCA88, 0x601E0D, 0xC18336, "wire_copper", false, "wire_dense_copper", true),
    RED_COPPER("red_copper", "mingrade", 0xFFBA7D, 0xAF1700, 0xE44C0F, "wire_red_copper", false, "wire_dense_red_copper", true),
    STEEL("steel", "steel", 0xAFAFAF, 0x0F0F0F, 0x4A4A4A, "wire_fine_steel", true, null, false),
    LEAD("lead", "lead", 0xA6A6B2, 0x03030F, 0x646470, "wire_fine_lead", true, null, false),
    ALUMINIUM("aluminium", "aluminum", 0xFFFFFF, 0x344550, 0xD0B8EB, "wire_aluminium", false, null, false),
    TUNGSTEN("tungsten", "tungsten", 0x868686, 0x000000, 0x977474, "wire_tungsten", false, "wire_dense_tungsten", true),
    TITANIUM("titanium", "titanium", 0xF7F3F2, 0x4F4C4B, 0xA99E79, null, false, "wire_dense_titanium", true);

    private final String itemName;
    private final String tagName;
    private final int solidColorLight;
    private final int solidColorDark;
    private final int moltenColor;
    private final String fineTexture;
    private final boolean fineTinted;
    private final String denseTexture;
    private final boolean denseTinted;

    WireMaterial(String itemName, String tagName, int solidColorLight, int solidColorDark, int moltenColor,
                 String fineTexture, boolean fineTinted, String denseTexture, boolean denseTinted) {
        this.itemName = itemName;
        this.tagName = tagName;
        this.solidColorLight = solidColorLight;
        this.solidColorDark = solidColorDark;
        this.moltenColor = moltenColor;
        this.fineTexture = fineTexture;
        this.fineTinted = fineTinted;
        this.denseTexture = denseTexture;
        this.denseTinted = denseTinted;
    }

    public String itemName() { return itemName; }
    public String tagName() { return tagName; }
    public int solidColorLight() { return solidColorLight; }
    public int solidColorDark() { return solidColorDark; }
    public int moltenColor() { return moltenColor; }
    /** Texture path below {@code hbm:textures/item/}, or {@code null} if the material had no fine wires. */
    public String fineTexture() { return fineTexture; }
    /** Whether the sprite is greyscale and needs the {@code moltenColor} tint. */
    public boolean fineTinted() { return fineTinted; }
    /** Texture path below {@code hbm:textures/item/}, or {@code null} if the material had no dense wires. */
    public String denseTexture() { return denseTexture; }
    /** Whether the sprite is greyscale and needs the {@code moltenColor} tint. */
    public boolean denseTinted() { return denseTinted; }
}
