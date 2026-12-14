package com.hbm.port.block.crane;

import net.minecraft.world.item.Item;

/**
 * Port of {@code ItemMetaUpgrade(3)} for {@code upgrade_stack} and {@code upgrade_ejector}.
 *
 * <p>1.20 has no item metadata subtypes, so the three original damage values 0..2 are registered as
 * the three typed items {@code upgrade_stack_1..3} and {@code upgrade_ejector_1..3}. The tier is
 * 0..2 and drives the original extractor/grabber/unboxer tables.</p>
 */
public class CraneUpgradeItem extends Item {
    public enum Kind { STACK, EJECTOR }

    private final Kind kind;
    private final int tier;

    public CraneUpgradeItem(Kind kind, int tier) {
        super(new Item.Properties().stacksTo(1));
        this.kind = kind;
        this.tier = tier;
    }

    public Kind kind() { return this.kind; }
    public int tier() { return this.tier; }

    /** The slot lookup used by the cranes: -1 when the slot does not hold this kind of upgrade. */
    public static int tierOf(Item item, Kind kind) {
        return item instanceof CraneUpgradeItem upgrade && upgrade.kind == kind ? upgrade.tier : -1;
    }
}
