package com.hbm.port.material.parts2;

/**
 * Shell materials of the 1.7.10 autogen item {@code ModItems.shell}
 * ({@code ItemAutogen(MaterialShapes.SHELL)}, registered with the {@code shellntm} override name).
 *
 * <p>Ported materials that had {@code MaterialShapes.SHELL} in their autogen set: titanium, copper,
 * aluminium and steel. The port registers {@code shell_titanium}, {@code shell_copper},
 * {@code shell_aluminium} and {@code shell_steel}. Iron has no shell in the original either. Colours are
 * the original {@code Mats} palette; the greyscale {@code shell.png} is tinted with {@code moltenColor}.</p>
 */
public enum ShellMaterial {
    TITANIUM("shell_titanium", "titanium", 0xF7F3F2, 0x4F4C4B, 0xA99E79),
    COPPER("shell_copper", "copper", 0xFDCA88, 0x601E0D, 0xC18336),
    ALUMINIUM("shell_aluminium", "aluminum", 0xFFFFFF, 0x344550, 0xD0B8EB),
    STEEL("shell_steel", "steel", 0xAFAFAF, 0x0F0F0F, 0x4A4A4A);

    private final String id;
    private final String tagName;
    private final int solidColorLight;
    private final int solidColorDark;
    private final int moltenColor;

    ShellMaterial(String id, String tagName, int solidColorLight, int solidColorDark, int moltenColor) {
        this.id = id;
        this.tagName = tagName;
        this.solidColorLight = solidColorLight;
        this.solidColorDark = solidColorDark;
        this.moltenColor = moltenColor;
    }

    /** Port item id, e.g. {@code shell_steel}. */
    public String id() { return id; }

    /** Original ore dictionary suffix ({@code shellSteel}), lower cased for the Forge tag. */
    public String tagName() { return tagName; }

    public int solidColorLight() { return solidColorLight; }
    public int solidColorDark() { return solidColorDark; }
    public int moltenColor() { return moltenColor; }
}
