package com.hbm.port.api.fluid.trait;

/**
 * Port of {@code com.hbm.inventory.fluid.trait.FT_Combustible}.
 *
 * <p>Only the data half is ported: the fuel grade and the combustion energy in HE per bucket.
 * The original tooltip and the localized grade names are omitted.</p>
 */
public class FT_Combustible extends FluidTrait {
    protected FuelGrade fuelGrade;
    protected long combustionEnergy;

    public FT_Combustible() { }

    public FT_Combustible(FuelGrade grade, long energy) {
        this.fuelGrade = grade;
        this.combustionEnergy = energy;
    }

    public long getCombustionEnergy() {
        return this.combustionEnergy;
    }

    public FuelGrade getGrade() {
        return this.fuelGrade;
    }

    /** {@code FT_Combustible.FuelGrade}, values and declaration order unchanged. */
    public enum FuelGrade {
        /** Heating and industrial oil, e.g. the star engine or iGen. */
        LOW,
        /** Petroil, e.g. the diesel generator. */
        MEDIUM,
        /** Diesel and gasoline, e.g. the HP engine. */
        HIGH,
        /** Kerosene and other light aviation fuels, e.g. the turbofan. */
        AERO,
        /** Fuel gases like NG, PG and syngas, e.g. the gas turbine. */
        GAS
    }
}
