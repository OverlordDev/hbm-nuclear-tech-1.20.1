package com.hbm.port.machine.reactorlegacy;

import net.minecraft.world.item.Item;

/**
 * Port of {@code com.hbm.items.machine.ItemDepletedFuel} for one research-reactor plate fuel.
 * The original item had two damage variants (0 and 1, "hot"); the port keeps one item because
 * 1.20.1 has no item damage. The reactor's {@code fuelMap} only uses the item identity, so the
 * depletion product is exact.
 */
public class WastePlateItem extends Item {
    private final PlateFuelType type;

    public WastePlateItem(Properties properties, PlateFuelType type) {
        super(properties);
        this.type = type;
    }

    public PlateFuelType type() { return this.type; }
}
