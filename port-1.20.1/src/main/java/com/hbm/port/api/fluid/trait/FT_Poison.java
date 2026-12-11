package com.hbm.port.api.fluid.trait;

/**
 * Port of the deprecated {@code com.hbm.inventory.fluid.trait.FT_Poison}; kept because the
 * original still uses it for mercury, fracking solution and similar fluids. New content should
 * use a toxin trait instead, exactly as the original comment says.
 */
@Deprecated
public class FT_Poison extends FluidTrait {
    protected boolean withering = false;
    protected int level = 0;

    public FT_Poison() { }

    public FT_Poison(boolean withering, int level) {
        this.withering = withering;
        this.level = level;
    }

    public boolean isWithering() {
        return this.withering;
    }

    public int getLevel() {
        return this.level;
    }
}
