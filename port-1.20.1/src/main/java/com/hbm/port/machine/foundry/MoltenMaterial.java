package com.hbm.port.machine.foundry;

import java.util.Locale;

/**
 * Minimal port of {@code com.hbm.inventory.material.NTMMaterial}: the material identity, molten
 * colour and smelting conversion used by {@code CrucibleRecipes}. Ore-dictionary autogen, traits
 * and hazard registration are not part of the foundry slice.
 */
public final class MoltenMaterial {
    public enum SmeltingBehavior { NOT_SMELTABLE, VAPORIZES, BREAKS, SMELTABLE, ADDITIVE }

    private final int id;
    private final String name;
    private final String tagName;
    private final int solidColorLight;
    private final int solidColorDark;
    private final int moltenColor;
    private SmeltingBehavior behavior = SmeltingBehavior.NOT_SMELTABLE;
    private MoltenMaterial smeltsInto = this;
    private int convIn = 1;
    private int convOut = 1;

    MoltenMaterial(int id, String name, String tagName, int solidColorLight, int solidColorDark, int moltenColor) {
        this.id = id;
        this.name = name;
        this.tagName = tagName;
        this.solidColorLight = solidColorLight;
        this.solidColorDark = solidColorDark;
        this.moltenColor = moltenColor;
    }

    public int id() { return id; }
    public String name() { return name; }
    /** Lower-case name used for the {@code forge:<shape>/<name>} item tags. */
    public String tagName() { return tagName; }
    public int solidColorLight() { return solidColorLight; }
    public int solidColorDark() { return solidColorDark; }
    public int moltenColor() { return moltenColor; }
    public SmeltingBehavior behavior() { return behavior; }
    public MoltenMaterial smeltsInto() { return smeltsInto; }
    public int convIn() { return convIn; }
    public int convOut() { return convOut; }

    /** {@code NTMMaterial.getUnlocalizedName()}. */
    public String unlocalizedName() { return "hbmmat." + name.toLowerCase(Locale.US); }

    MoltenMaterial behavior(SmeltingBehavior behavior) { this.behavior = behavior; return this; }

    MoltenMaterial conversion(MoltenMaterial target, int in, int out) {
        this.smeltsInto = target;
        this.convIn = in;
        this.convOut = out;
        return this;
    }

    @Override public String toString() { return name + " (" + id + ")"; }
}
