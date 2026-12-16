package com.hbm.port.weapon.mods;

import java.util.Locale;

/**
 * Flattened port of {@code GunFactory.EnumModGeneric}: the eighteen material receiver upgrades of
 * the original {@code weapon_mod_generic} metadata item, in original ordinal order.
 */
public enum EnumModGeneric {
    IRON_DAMAGE, IRON_DURA,
    STEEL_DAMAGE, STEEL_DURA,
    DURA_DAMAGE, DURA_DURA,
    DESH_DAMAGE, DESH_DURA,
    WSTEEL_DAMAGE, WSTEEL_DURA,
    FERRO_DAMAGE, FERRO_DURA,
    TCALLOY_DAMAGE, TCALLOY_DURA,
    BIGMT_DAMAGE, BIGMT_DURA,
    BRONZE_DAMAGE, BRONZE_DURA;

    private final String suffix = name().toLowerCase(Locale.ROOT);

    public String id() { return "weapon_mod_generic_" + suffix; }
    public String texture() { return "weapon_mod_generic." + suffix; }
    public String langKey() { return "item.hbm." + id(); }
    public int meta() { return ordinal(); }
}
