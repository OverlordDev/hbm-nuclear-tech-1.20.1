package com.hbm.port.api.fluid.trait;

/**
 * Port of {@code com.hbm.inventory.fluid.trait.FT_Corrosive}. The rating is the original
 * {@code 0..100} value; the tooltip is omitted.
 */
public class FT_Corrosive extends FluidTrait {
    private int rating;

    public FT_Corrosive() { }

    public FT_Corrosive(int rating) {
        this.rating = rating;
    }

    public int getRating() {
        return this.rating;
    }

    public boolean isHighlyCorrosive() {
        return this.rating > 50;
    }
}
