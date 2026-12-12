package com.hbm.port.material.hazmat;

import net.minecraft.world.item.ArmorItem;

/**
 * Radiation protection carried by the hazmat suits, taken from the original
 * {@code HazmatRegistry} entries rather than from an {@code ArmorFSB} field: the 1.7.10 suits
 * never called {@code setRadResist}, they were registered with a full-set coefficient multiplied
 * by the per-slot shares below. There is no radiation damage system in the port yet, so the
 * values are exposed as data for the future system and are not applied to any damage event.
 */
public interface HazmatProtection {
    /** {@code HazmatRegistry.helmet}. */
    double HELMET_SHARE = 0.2D;
    /** {@code HazmatRegistry.chest}. */
    double CHEST_SHARE = 0.4D;
    /** {@code HazmatRegistry.legs}. */
    double LEGS_SHARE = 0.3D;
    /** {@code HazmatRegistry.boots}. */
    double BOOTS_SHARE = 0.1D;

    /** The resistance this piece contributes, i.e. full-set coefficient times its slot share. */
    double getRadiationResistance();

    static double share(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> HELMET_SHARE;
            case CHESTPLATE -> CHEST_SHARE;
            case LEGGINGS -> LEGS_SHARE;
            case BOOTS -> BOOTS_SHARE;
        };
    }
}
