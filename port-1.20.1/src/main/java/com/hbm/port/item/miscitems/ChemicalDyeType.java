package com.hbm.port.item.miscitems;

import java.util.Locale;

/**
 * The 16 {@code ItemChemicalDye.EnumChemDye} values in original ordinal order with their
 * {@code getColorFromItemStack} pass-1 colours and original lang suffixes.
 */
public enum ChemicalDyeType {
    BLACK(1973019),
    RED(11743532),
    GREEN(3887386),
    BROWN(5320730),
    BLUE(2437522),
    PURPLE(8073150),
    CYAN(2651799),
    SILVER(11250603),
    GRAY(4408131),
    PINK(14188952),
    LIME(4312372),
    YELLOW(14602026),
    LIGHTBLUE(6719955),
    MAGENTA(12801229),
    ORANGE(15435844),
    WHITE(15790320);

    public final int color;

    ChemicalDyeType(int color) {
        this.color = color;
    }

    public int meta() {
        return ordinal();
    }

    public String suffix() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String itemId() {
        return "chemical_dye_" + suffix();
    }
}
