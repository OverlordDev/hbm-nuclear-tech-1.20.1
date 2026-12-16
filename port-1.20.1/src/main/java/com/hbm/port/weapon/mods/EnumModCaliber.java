package com.hbm.port.weapon.mods;

import java.util.Locale;

/**
 * Flattened port of {@code GunFactory.EnumModCaliber}: the eight caliber conversion kits of the
 * original {@code weapon_mod_caliber} metadata item, in original ordinal order.
 */
public enum EnumModCaliber {
    P9, P45, P22, M357, M44, R556, R762, BMG50;

    private final String suffix = name().toLowerCase(Locale.ROOT);

    public String id() { return "weapon_mod_caliber_" + suffix; }
    public String texture() { return "weapon_mod_caliber." + suffix; }
    public String langKey() { return "item.hbm." + id(); }
    public int meta() { return ordinal(); }
}
