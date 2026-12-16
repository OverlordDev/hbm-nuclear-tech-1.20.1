package com.hbm.port.item.miscitems;

import java.util.Locale;

/** The 4 values of 1.7.10 {@code ItemCircuitStarComponent.CircuitComponentType}. */
public enum CircuitComponentType {
    CHIPSET,
    CPU,
    RAM,
    CARD;

    public String suffix() {
        return name().toLowerCase(Locale.ROOT);
    }

    public int meta() {
        return ordinal();
    }

    public String itemId() {
        return "circuit_star_component_" + suffix();
    }
}
