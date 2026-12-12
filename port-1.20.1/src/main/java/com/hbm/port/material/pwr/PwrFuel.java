package com.hbm.port.material.pwr;

/**
 * One row of {@code ItemPWRFuel.EnumPWRFuel} from the 1.7.10 source.
 *
 * <p>{@code heatEmission} is the original TU per flux, {@code yield} the total energy yield
 * (1,000,000,000 for every rod except the two BFB rods, which use 250,000,000) and
 * {@code function} the reactivity curve. The original consumed one fresh rod and produced one
 * hot rod of the same ordinal; the hot rod then became a depleted rod of the same ordinal in the
 * fuel pool, so every row carries both item names for the reactor stage.</p>
 *
 * <p>{@code baseRadiation} is the fresh-rod RADIATION hazard from
 * {@code HazardRegistry.registerPWRFuel}; hot and depleted rods use ten times that value, and
 * hot rods additionally carry the original HOT hazard of five.</p>
 */
public record PwrFuel(String id, String item, String hotItem, String depletedItem, double heatEmission,
                      double yield, Function function, float baseRadiation) {
    /** Radiation of the hot rod: {@code baseRadiation * 10}. */
    public float hotRadiation() { return baseRadiation * 10F; }

    /** Radiation of the depleted rod: {@code baseRadiation * 10}. */
    public float depletedRadiation() { return baseRadiation * 10F; }

    /** The original {@code HazardTypeHot} entry of a hot rod. */
    public float hotHazard() { return 5F; }
}
