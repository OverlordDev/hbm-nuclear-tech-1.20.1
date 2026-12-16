package com.hbm.port.weapon.mods;

import java.util.Locale;

/**
 * Flattened port of {@code GunFactory.EnumModSpecial}: the twenty-nine special weapon upgrades
 * of the original {@code weapon_mod_special} metadata item, in original ordinal order.
 */
public enum EnumModSpecial {
    SILENCER, SCOPE, SAW, GREASEGUN, SLOWDOWN,
    SPEEDUP, CHOKE, SPEEDLOADER,
    FURNITURE_GREEN, FURNITURE_BLACK, BAYONET,
    STACK_MAG, SKIN_SATURNITE, LAS_SHOTGUN,
    LAS_CAPACITOR, LAS_AUTO,
    NICKEL, DOUBLOONS,
    DRILL_HSS, DRILL_WEAPONSTEEL, DRILL_TCALLOY, DRILL_SATURNITE,
    ENGINE_DIESEL, ENGINE_AVIATION, ENGINE_ELECTRIC, ENGINE_TURBO,
    MAGNET, SIFTER, CANISTERS;

    private final String suffix = name().toLowerCase(Locale.ROOT);

    public String id() { return "weapon_mod_special_" + suffix; }
    public String texture() { return "weapon_mod_special." + suffix; }
    public String langKey() { return "item.hbm." + id(); }
    public int meta() { return ordinal(); }
}
