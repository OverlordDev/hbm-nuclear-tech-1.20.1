package com.hbm.port.armor;

/**
 * Port of {@code ItemModIron} ({@code cladding_iron}): cladding slot, applies to every piece and
 * carries the original +0.5 knockback resistance modifier (with the {@link ArmorModHandler#UUIDs}
 * of the armor type). The port has no armor-mod attribute tick, so the bonus is exposed as data
 * ({@link #knockbackResistance()}) instead of being applied to the wearer.
 */
public class IronCladdingItem extends ArmorModItem {
    /** {@code ItemModIron.getModifiers}: +0.5 knockback resistance. */
    public static final double KNOCKBACK_RESISTANCE = 0.5D;

    public IronCladdingItem() {
        super(ArmorModHandler.cladding, true, true, true, true);
    }

    public double knockbackResistance() {
        return KNOCKBACK_RESISTANCE;
    }
}
