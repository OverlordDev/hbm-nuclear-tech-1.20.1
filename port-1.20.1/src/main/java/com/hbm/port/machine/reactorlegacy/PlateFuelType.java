package com.hbm.port.machine.reactorlegacy;

/**
 * The seven chemical forms of the legacy research reactor's plate fuel, with the original
 * {@code ModItems} life times, response functions and reactivities, and the original
 * {@code TileEntityReactorResearch.fuelMap} depletion products.
 *
 * <p>The original waste stack used damage 1 of the depleted item (a "hot" variant that only
 * changes the tint and adds the waste-cooling tooltip). The port has no item damage and the
 * reactor's {@code fuelMap} does not read that damage, so each fuel maps to its single depleted
 * item. The omission of the hot tint/tooltip is documented in {@code NOTES.md}.</p>
 */
public enum PlateFuelType {
    U233("plate_fuel_u233", "waste_plate_u233", 2_200_000, Function.SQUARE_ROOT, 50),
    U235("plate_fuel_u235", "waste_plate_u235", 2_200_000, Function.SQUARE_ROOT, 40),
    MOX("plate_fuel_mox", "waste_plate_mox", 2_400_000, Function.LOGARITHM, 50),
    PU239("plate_fuel_pu239", "waste_plate_pu239", 2_000_000, Function.NEGATIVE_QUADRATIC, 50),
    SA326("plate_fuel_sa326", "waste_plate_sa326", 2_000_000, Function.LINEAR, 80),
    RA226BE("plate_fuel_ra226be", "waste_plate_ra226be", 1_300_000, Function.PASSIVE, 30),
    PU238BE("plate_fuel_pu238be", "waste_plate_pu238be", 1_000_000, Function.PASSIVE, 50);

    /** {@code ItemPlateFuel.FunctionEnum}. */
    public enum Function {
        LOGARITHM, SQUARE_ROOT, NEGATIVE_QUADRATIC, LINEAR, PASSIVE
    }

    private final String id;
    private final String wasteId;
    private final int lifeTime;
    private final Function function;
    private final int reactivity;

    PlateFuelType(String id, String wasteId, int lifeTime, Function function, int reactivity) {
        this.id = id;
        this.wasteId = wasteId;
        this.lifeTime = lifeTime;
        this.function = function;
        this.reactivity = reactivity;
    }

    public String id() { return this.id; }
    public String wasteId() { return this.wasteId; }
    public int lifeTime() { return this.lifeTime; }
    public Function function() { return this.function; }
    public int reactivity() { return this.reactivity; }
}
