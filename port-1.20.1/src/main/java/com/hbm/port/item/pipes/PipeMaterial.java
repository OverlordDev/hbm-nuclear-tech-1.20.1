package com.hbm.port.item.pipes;

/**
 * Materials of the 1.7.10 autogen item {@code ModItems.pipe}
 * ({@code ItemAutogen(MaterialShapes.PIPE)}, unlocalized name {@code pipentm}).
 *
 * <p>Seven materials had {@code PIPE} in their {@code Mats} autogen set: iron, copper,
 * aluminium, lead, steel, DuraSteel and rubber. Their ore dictionary entries were
 * {@code ntmpipe} plus the material name ({@code ntmpipeIron}, {@code ntmpipeAluminum},
 * {@code ntmpipeDuraSteel}, ...). The port keeps one item per material; steel is the
 * already registered deprecated {@code pipes_steel} item, so it is listed here for its
 * tag and palette but {@code registeredHere} is false and no second item is created.</p>
 *
 * <p>Item ids follow the port's {@code pipes_<material>} spelling of that steel item
 * ({@code pipes_aluminium} and {@code pipes_dura_steel}, like {@code ingot_aluminium}
 * and {@code ingot_dura_steel}); tag names keep the original ore dictionary spelling
 * lower cased ({@code aluminum}, {@code durasteel}), as the existing Forge tags do.
 * Colours are the original {@code Mats} palette.</p>
 */
public enum PipeMaterial {
    IRON("pipes_iron", "iron", "Iron", 0xFFFFFF, 0x353535, 0xFFA259, true),
    COPPER("pipes_copper", "copper", "Copper", 0xFDCA88, 0x601E0D, 0xC18336, true),
    ALUMINIUM("pipes_aluminium", "aluminum", "Aluminum", 0xFFFFFF, 0x344550, 0xD0B8EB, true),
    LEAD("pipes_lead", "lead", "Lead", 0xA6A6B2, 0x03030F, 0x646470, true),
    STEEL("pipes_steel", "steel", "Steel", 0xAFAFAF, 0x0F0F0F, 0x4A4A4A, false),
    DURA("pipes_dura_steel", "durasteel", "DuraSteel", 0x82A59C, 0x06281E, 0x42665C, true),
    RUBBER("pipes_rubber", "rubber", "Rubber", 0x817F75, 0x0F0D03, 0x4B4A3F, true);

    private final String id;
    private final String tagName;
    private final String oreName;
    private final int solidColorLight;
    private final int solidColorDark;
    private final int moltenColor;
    private final boolean registeredHere;

    PipeMaterial(String id, String tagName, String oreName, int solidColorLight, int solidColorDark, int moltenColor, boolean registeredHere) {
        this.id = id;
        this.tagName = tagName;
        this.oreName = oreName;
        this.solidColorLight = solidColorLight;
        this.solidColorDark = solidColorDark;
        this.moltenColor = moltenColor;
        this.registeredHere = registeredHere;
    }

    /** Port item id, e.g. {@code pipes_copper}. */
    public String id() { return id; }

    /** Forge tag suffix below {@code forge:pipes/}, e.g. {@code aluminum}. */
    public String tagName() { return tagName; }

    /** Original ore dictionary name, e.g. {@code ntmpipeCopper}. */
    public String oreDictName() { return "ntmpipe" + oreName; }

    public int solidColorLight() { return solidColorLight; }

    public int solidColorDark() { return solidColorDark; }

    public int moltenColor() { return moltenColor; }

    /** False only for steel, whose {@code pipes_steel} item already exists in the port. */
    public boolean registeredHere() { return registeredHere; }
}
