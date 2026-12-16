package com.hbm.port.machine.workshop;

/**
 * The molten materials that the ported {@code hbm:rotary_furnace} recipes produce.
 *
 * <p>The original output is a {@code Mats.MaterialStack} with the numeric material id and an
 * amount in material units. The port has no {@code Mats}/{@code MaterialShapes} system, so this
 * enum carries the original ids, names, display names and {@code moltenColor} values of the five
 * materials the ported recipes can output. The shape quantities of {@code MaterialShapes} are
 * kept as constants so the ingot/block conversion is the original one:
 * {@code NUGGET = 8}, {@code INGOT = 72}, {@code BLOCK = 648} and
 * {@code maxOutput = BLOCK.q(16) = 10,368}.</p>
 */
public enum RotaryMaterial {
    /** {@code Mats.MAT_STEEL}: id {@code _AS + 0}, molten 0x4A4A4A. */
    STEEL(30, "Steel", "Steel", 0x4A4A4A),
    /** {@code Mats.MAT_SATURN}: id {@code _AS + 4} ({@code BIGMT}), molten 0x30A4B7. */
    SATURNITE(34, "Saturnite", "Saturnite", 0x30A4B7),
    /** {@code Mats.MAT_DESH}: id {@code _AS + 12}, molten 0xF22929. */
    DESH(42, "WorkersAlloy", "Desh", 0xF22929),
    /** {@code Mats.MAT_GUNMETAL}: id {@code _AS + 19}, molten 0xF9C62C. */
    GUNMETAL(49, "GunMetal", "Gunmetal", 0xF9C62C),
    /** {@code Mats.MAT_WEAPONSTEEL}: id {@code _AS + 20}, molten 0x808080. */
    WEAPONSTEEL(50, "WeaponSteel", "Weapon Steel", 0x808080),
    /** {@code Mats.MAT_ALUMINIUM}: id 1300, molten 0xD0B8EB. */
    ALUMINIUM(1300, "Aluminum", "Aluminum", 0xD0B8EB),
    /** {@code Mats.MAT_TITANIUM}: id 2200, molten 0xA99E79. */
    TITANIUM(2200, "Titanium", "Titanium", 0xA99E79);

    /** {@code MaterialShapes.NUGGET.quantity}. */
    public static final int NUGGET_UNITS = 8;
    /** {@code MaterialShapes.INGOT.quantity}, also {@code INGOT.q(1)}. */
    public static final int INGOT_UNITS = 72;
    /** {@code MaterialShapes.BLOCK.quantity}. */
    public static final int BLOCK_UNITS = 648;
    /** {@code TileEntityMachineRotaryFurnace.maxOutput = MaterialShapes.BLOCK.q(16)}. */
    public static final int MAX_OUTPUT = BLOCK_UNITS * 16;

    private final int id;
    private final String materialName;
    private final String displayName;
    private final int moltenColor;

    RotaryMaterial(int id, String materialName, String displayName, int moltenColor) {
        this.id = id;
        this.materialName = materialName;
        this.displayName = displayName;
        this.moltenColor = moltenColor;
    }

    /** Original {@code NTMMaterial.id}. */
    public int id() { return this.id; }

    /** Original {@code matByName} key, the name used by the recipe JSON output array. */
    public String materialName() { return this.materialName; }

    /** English name from {@code hbmmat.<name>}. */
    public String displayName() { return this.displayName; }

    /** Original {@code NTMMaterial.moltenColor}. */
    public int moltenColor() { return this.moltenColor; }

    /** {@code Mats.matByName.get(name)}; null when the name is not a ported material. */
    public static RotaryMaterial byName(String name) {
        for (RotaryMaterial material : values()) if (material.materialName.equals(name)) return material;
        return null;
    }

    /** {@code Mats.matById.get(id)}; null for unported ids. */
    public static RotaryMaterial byId(int id) {
        for (RotaryMaterial material : values()) if (material.id == id) return material;
        return null;
    }

    /**
     * {@code Mats.formatAmount} with the original shape quantities: blocks, then ingots, then
     * nuggets, then single quanta.
     */
    public static String format(int amount) {
        StringBuilder format = new StringBuilder();
        int rest = Math.max(amount, 0);
        int blocks = rest / BLOCK_UNITS;
        rest -= blocks * BLOCK_UNITS;
        int ingots = rest / INGOT_UNITS;
        rest -= ingots * INGOT_UNITS;
        int nuggets = rest / NUGGET_UNITS;
        rest -= nuggets * NUGGET_UNITS;
        append(format, blocks, "Block");
        append(format, ingots, "Ingot");
        append(format, nuggets, "Nugget");
        append(format, rest, "Quantum");
        return format.length() == 0 ? "Empty" : format.toString().trim();
    }

    private static void append(StringBuilder builder, int count, String name) {
        if (count <= 0) return;
        builder.append(count).append(' ').append(name);
        if (count != 1) builder.append('s');
        builder.append(' ');
    }
}
