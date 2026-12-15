package com.hbm.port.machine.assembly;

import net.minecraft.world.item.Item;

/**
 * Port of {@code com.hbm.items.machine.ItemMachineUpgrade}. The original subtypes (speed, effect,
 * power, overdrive, ...) used one item with a Java field; this port uses one item instance per
 * original id so the ids, textures and tiers stay exactly the same.
 */
public class MachineUpgradeItem extends Item {
    public enum UpgradeType {
        SPEED,
        EFFECT,
        POWER,
        OVERDRIVE,
        /** {@code ItemMachineUpgrade.UpgradeType.AFTERBURN}, the turbofan's afterburner tier. */
        AFTERBURN,
        /** {@code ItemMachineUpgrade.UpgradeType.FORTUNE}, the mining laser fortune tier (exp1). */
        FORTUNE,
        /**
         * {@code ItemMachineUpgrade.UpgradeType.SPECIAL}, the default type of the plain
         * constructor: the forcefield radius/health upgrades (recipes2b).
         */
        SPECIAL
    }

    private final UpgradeType type;
    private final int tier;

    public MachineUpgradeItem(Properties properties, UpgradeType type, int tier) {
        super(properties);
        this.type = type;
        this.tier = tier;
    }

    public UpgradeType type() { return type; }
    public int tier() { return tier; }
}
