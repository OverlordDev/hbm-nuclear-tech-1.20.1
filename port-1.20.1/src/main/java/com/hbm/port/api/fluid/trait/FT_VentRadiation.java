package com.hbm.port.api.fluid.trait;

/**
 * Port of {@code com.hbm.inventory.fluid.trait.FT_VentRadiation}.
 *
 * <p>Only the {@code radPerMB} data is kept. The original {@code onFluidRelease} added chunk
 * radiation; radiation is out of scope for this slice, so releasing a radioactive fluid has no
 * effect yet.</p>
 */
public class FT_VentRadiation extends FluidTrait {
    private float radPerMB = 0;

    public FT_VentRadiation() { }

    public FT_VentRadiation(float rad) {
        this.radPerMB = rad;
    }

    public float getRadPerMB() {
        return this.radPerMB;
    }
}
