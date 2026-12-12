package com.hbm.port.material.waste;

import net.minecraft.world.item.Item;

/**
 * Port of {@code com.hbm.items.special.ItemNuclearWaste}, the plain waste pellet item.
 *
 * <p>The original class only overrode {@code hasCustomEntity}, {@code getEntityLifespan} and
 * {@code createEntity} to swap the dropped stack for an invulnerable, non-despaning
 * {@code EntityItemWaste}. This slice does not register that entity type, so the item keeps no
 * behaviour; the omission is recorded in {@code merge/waste/NOTES.md}. No tooltip and no subtype
 * metadata existed in the original, and the stack size stays at the default 64.</p>
 */
public class NuclearWasteItem extends Item {
    public NuclearWasteItem(Properties properties) {
        super(properties);
    }
}
