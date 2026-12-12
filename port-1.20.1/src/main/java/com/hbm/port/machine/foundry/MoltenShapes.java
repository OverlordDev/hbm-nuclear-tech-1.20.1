package com.hbm.port.machine.foundry;

/**
 * The quanta of the shapes relevant to the foundry, copied from
 * {@code com.hbm.inventory.material.MaterialShapes}. One ingot is 72 quanta and one block is 648,
 * so a nugget is 8 and a billet is 48.
 */
public enum MoltenShapes {
    QUANTUM(1, "quantum"),
    NUGGET(8, "nugget"),
    BILLET(48, "billet"),
    INGOT(72, "ingot"),
    DUST(72, "dust"),
    PLATE(72, "plate"),
    GEM(72, "gem"),
    WIRE(9, "wireFine"),
    CASTPLATE(216, "plateTriple"),
    DENSEWIRE(72, "wireDense"),
    SHELL(288, "shell"),
    PIPE(216, "ntmpipe"),
    BLOCK(648, "block");

    private final int quantity;
    private final String legacyName;

    MoltenShapes(int quantity, String legacyName) {
        this.quantity = quantity;
        this.legacyName = legacyName;
    }

    public int quantity() { return quantity; }
    /** {@code MaterialShapes.name()}, used by the original mesh/recipe code. */
    public String legacyName() { return legacyName; }

    public int q(int amount) { return quantity * amount; }

    /** {@code forge} item tag path for this shape, or null when the shape has no item tag. */
    public String tagPath(MoltenMaterial material) {
        return switch (this) {
            case NUGGET -> "nuggets/" + material.tagName();
            case BILLET -> "billets/" + material.tagName();
            case INGOT -> "ingots/" + material.tagName();
            case DUST -> "dusts/" + material.tagName();
            case PLATE -> "plates/" + material.tagName();
            case GEM -> "gems/" + material.tagName();
            case WIRE -> "wires/fine/" + material.tagName();
            case CASTPLATE -> "plates/cast_" + material.tagName();
            case DENSEWIRE -> "wires/dense/" + material.tagName();
            case SHELL -> "shells/" + material.tagName();
            case BLOCK -> "storage_blocks/" + material.tagName();
            default -> null;
        };
    }
}
