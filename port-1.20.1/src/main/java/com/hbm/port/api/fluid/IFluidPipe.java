package com.hbm.port.api.fluid;

/**
 * Port of {@code api.hbm.fluidmk2.IFluidPipeMK2} / {@code IFluidPipeSingle}: a typed duct.
 *
 * <p>In 1.7.10 {@code createNode(FluidType)} lived on the interface and cast {@code this} to
 * {@code TileEntity} to read its coordinates. 1.20.1 block entities carry that information on
 * {@code BlockEntity}, so node construction moved to
 * {@link com.hbm.port.fluid.FluidDuctEntity}; the pipe contract itself is just the type.</p>
 */
public interface IFluidPipe extends IFluidConnector {
    /** Named {@code getFluidType} because {@code BlockEntity#getType()} already exists in 1.20.1. */
    HbmFluid getFluidType();

    void setFluidType(HbmFluid type);
}
