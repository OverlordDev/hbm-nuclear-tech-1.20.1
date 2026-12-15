package com.hbm.port.item.partsauto;

/**
 * The two {@code MaterialShapes.SHELL} materials of {@code ModItems.shell} that the earlier
 * parts2 slice did not port: weapon steel and saturnite ({@code BIGMT}).
 *
 * <p>Six materials had {@code SHELL} in their autogen set (titanium, copper, aluminium,
 * steel, weapon steel, saturnite); the first four already exist port-side as
 * {@code shell_titanium} {@code shell_copper} {@code shell_aluminium} {@code shell_steel}
 * (see {@code com.hbm.port.material.parts2.ShellMaterial}) and are not re-registered here.
 * These two follow the same convention: {@code shell_<material>}, sharing the byte-identical
 * original {@code shell.png} sprite tinted with the material {@code moltenColor}, ore
 * dictionary {@code shellWeaponSteel} / {@code shellSaturnite}.</p>
 */
public enum AdditionalShellMaterial {
    WEAPONSTEEL("shell_weaponsteel", "weaponsteel", "WeaponSteel", 0xA0A0A0, 0x000000, 0x808080),
    SATURNITE("shell_saturnite", "saturnite", "Saturnite", 0x3AC4DA, 0x09282C, 0x30A4B7);

    private final String id;
    private final String tagName;
    private final String oreName;
    private final int solidColorLight;
    private final int solidColorDark;
    private final int moltenColor;

    AdditionalShellMaterial(String id, String tagName, String oreName, int solidColorLight, int solidColorDark, int moltenColor) {
        this.id = id;
        this.tagName = tagName;
        this.oreName = oreName;
        this.solidColorLight = solidColorLight;
        this.solidColorDark = solidColorDark;
        this.moltenColor = moltenColor;
    }

    /** Port item id, e.g. {@code shell_saturnite}. */
    public String id() { return id; }

    /** Forge tag suffix below {@code forge:shells/}, e.g. {@code saturnite}. */
    public String tagName() { return tagName; }

    /** Original ore dictionary name, e.g. {@code shellWeaponSteel}. */
    public String oreDictName() { return "shell" + oreName; }

    public int solidColorLight() { return solidColorLight; }

    public int solidColorDark() { return solidColorDark; }

    public int moltenColor() { return moltenColor; }
}
