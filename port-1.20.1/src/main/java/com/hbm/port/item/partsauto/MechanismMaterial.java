package com.hbm.port.item.partsauto;

/**
 * Materials of the 1.7.10 autogen item {@code ModItems.part_mechanism}
 * ({@code ItemAutogen(MaterialShapes.MECHANISM)}, shape quantity four ingots).
 *
 * <p>Three materials had {@code MECHANISM} in their {@code Mats} autogen set: gunmetal,
 * weapon steel and saturnite ({@code BIGMT}). Their ore dictionary entries were
 * {@code gunMechanism} plus the material name ({@code gunMechanismGunMetal},
 * {@code gunMechanismWeaponSteel}, {@code gunMechanismSaturnite}). The port registers one
 * item per material as {@code <material>_mechanism}, sharing the byte-identical original
 * {@code part_mechanism.png} sprite tinted with the material {@code moltenColor}, exactly
 * like the shell and pipe slices. Colours are the original {@code Mats} palette.</p>
 */
public enum MechanismMaterial {
    GUNMETAL("gunmetal_mechanism", "gunmetal", "GunMetal", 0xFFEF3F, 0xAD3600, 0xF9C62C),
    WEAPONSTEEL("weaponsteel_mechanism", "weaponsteel", "WeaponSteel", 0xA0A0A0, 0x000000, 0x808080),
    SATURNITE("saturnite_mechanism", "saturnite", "Saturnite", 0x3AC4DA, 0x09282C, 0x30A4B7);

    private final String id;
    private final String tagName;
    private final String oreName;
    private final int solidColorLight;
    private final int solidColorDark;
    private final int moltenColor;

    MechanismMaterial(String id, String tagName, String oreName, int solidColorLight, int solidColorDark, int moltenColor) {
        this.id = id;
        this.tagName = tagName;
        this.oreName = oreName;
        this.solidColorLight = solidColorLight;
        this.solidColorDark = solidColorDark;
        this.moltenColor = moltenColor;
    }

    /** Port item id, e.g. {@code gunmetal_mechanism}. */
    public String id() { return id; }

    /** Forge tag suffix below {@code forge:mechanisms/}, e.g. {@code weaponsteel}. */
    public String tagName() { return tagName; }

    /** Original ore dictionary name, e.g. {@code gunMechanismGunMetal}. */
    public String oreDictName() { return "gunMechanism" + oreName; }

    public int solidColorLight() { return solidColorLight; }

    public int solidColorDark() { return solidColorDark; }

    public int moltenColor() { return moltenColor; }
}
