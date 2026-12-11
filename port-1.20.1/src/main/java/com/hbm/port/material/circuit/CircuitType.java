package com.hbm.port.material.circuit;

import java.util.Locale;

/**
 * The 21 circuit subtypes of 1.7.10's {@code ItemCircuit.EnumCircuitType}, in the original declaration order.
 *
 * <p>The port registers one item per subtype, so the 1.7.10 metadata index becomes the item suffix. Every
 * subtype has its own sprite in the original jar; there is no fallback to the plain {@code circuit} texture.</p>
 */
public enum CircuitType {
    VACUUM_TUBE,
    CAPACITOR,
    CAPACITOR_TANTALIUM,
    PCB,
    SILICON,
    CHIP,
    CHIP_BISMOID,
    ANALOG,
    BASIC,
    ADVANCED,
    CAPACITOR_BOARD,
    BISMOID,
    CONTROLLER_CHASSIS,
    CONTROLLER,
    CONTROLLER_ADVANCED,
    QUANTUM,
    CHIP_QUANTUM,
    CONTROLLER_QUANTUM,
    ATOMIC_CLOCK,
    NUMITRON,
    CRYSTAL;

    private final String id = name().toLowerCase(Locale.ROOT);

    /** Lowercase subtype name, the 1.7.10 {@code name().toLowerCase(Locale.US)} used for unlocalised names and icons. */
    public String id() {
        return id;
    }

    /** Port item id, e.g. {@code circuit_vacuum_tube}. */
    public String itemName() {
        return "circuit_" + id;
    }

    /** Original sprite file name below {@code textures/items}, e.g. {@code circuit.vacuum_tube}. */
    public String sprite() {
        return "circuit." + id;
    }
}
