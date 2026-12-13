package com.hbm.port.api.fluid.trait;

/**
 * Port of {@code com.hbm.inventory.fluid.trait.FT_Pheromone}: the type index of a pheromone fluid,
 * 1 for the glyphid pheromone and 2 for the modified one. Only the data half is ported, like the
 * other traits; the original tooltip line is omitted.
 */
public class FT_Pheromone extends FluidTrait {
    private int type;

    public FT_Pheromone() { }

    public FT_Pheromone(int type) {
        this.type = type;
    }

    public int getType() {
        return this.type;
    }
}
