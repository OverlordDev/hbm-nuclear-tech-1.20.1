package com.hbm.port.material.tool.ability;

/**
 * Port of the {@code com.hbm.config.ToolConfig} fields the ability framework reads.
 *
 * <p>The port has no Forge config file for this slice, so the values are the defaults the original
 * config declared (recursion depth 1000, stone and netherrack vein mining disabled, every ability
 * enabled). The original class fields had different placeholder values that were always overwritten
 * by {@code ToolConfig.loadFromConfig} at startup.</p>
 */
public final class ToolAbilityConfig {
    public static int recursionDepth = 1000;
    public static boolean recursiveStone = false;
    public static boolean recursiveNetherrack = false;

    public static boolean abilityHammer = true;
    public static boolean abilityVein = true;
    public static boolean abilityLuck = true;
    public static boolean abilitySilk = true;
    public static boolean abilityFurnace = true;
    public static boolean abilityShredder = true;
    public static boolean abilityExplosion = true;

    private ToolAbilityConfig() { }
}
