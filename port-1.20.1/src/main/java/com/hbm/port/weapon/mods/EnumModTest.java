package com.hbm.port.weapon.mods;

import java.util.Locale;

/**
 * Flattened port of {@code GunFactory.EnumModTest}: the ten test upgrades of the original
 * {@code weapon_mod_test} metadata item. Every constant keeps the original ordinal order and
 * maps to id {@code weapon_mod_test_<lowercase name>}.
 */
public enum EnumModTest {
    FIRERATE, DAMAGE, MULTI,
    OVERRIDE_2_5, OVERRIDE_5, OVERRIDE_7_5, OVERRIDE_10, OVERRIDE_12_5, OVERRIDE_15, OVERRIDE_20;

    private final String suffix = name().toLowerCase(Locale.ROOT);

    public String id() { return "weapon_mod_test_" + suffix; }
    /** Original sprite below {@code textures/items}, e.g. {@code weapon_mod_test.damage}. */
    public String texture() { return "weapon_mod_test." + suffix; }
    public String langKey() { return "item.hbm." + id(); }
    /** Original metadata value. */
    public int meta() { return ordinal(); }
}
