package com.hbm.port.fluid;

import com.hbm.port.machine.BlastFurnaceProcess;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** External access to the blast furnace's hot-air input and flue-gas output. */
public class BlastFurnaceFluidHandler implements IFluidHandler {
    private final BlastFurnaceProcess process;
    private final Runnable onChange;

    public BlastFurnaceFluidHandler(BlastFurnaceProcess process, Runnable onChange) {
        this.process = process;
        this.onChange = onChange;
    }
    @Override public int getTanks() { return 2; }
    @Override public FluidStack getFluidInTank(int tank) {
        return switch (tank) {
            case 0 -> process.air() == 0 ? FluidStack.EMPTY : new FluidStack(HbmFluids.AIRBLAST.get(), process.air());
            case 1 -> process.flue() == 0 ? FluidStack.EMPTY : new FluidStack(HbmFluids.FLUE.get(), process.flue());
            default -> FluidStack.EMPTY;
        };
    }
    @Override public int getTankCapacity(int tank) { return switch (tank) { case 0 -> BlastFurnaceProcess.MAX_AIR; case 1 -> BlastFurnaceProcess.MAX_FLUE; default -> 0; }; }
    @Override public boolean isFluidValid(int tank, FluidStack stack) { return !stack.isEmpty() && (tank == 0 && stack.getFluid().isSame(HbmFluids.AIRBLAST.get())
                || tank == 1 && stack.getFluid().isSame(HbmFluids.FLUE.get())); }
    @Override public int fill(FluidStack resource, FluidAction action) {
        if (!isFluidValid(0, resource)) return 0;
        int amount = Math.min(resource.getAmount(), BlastFurnaceProcess.MAX_AIR - process.air());
        if (amount > 0 && action.execute()) { process.fillAir(amount); onChange.run(); }
        return amount;
    }
    @Override public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || !resource.getFluid().isSame(HbmFluids.FLUE.get())) return FluidStack.EMPTY;
        return drain(resource.getAmount(), action);
    }
    @Override public FluidStack drain(int maxDrain, FluidAction action) {
        int amount = Math.min(Math.max(maxDrain, 0), process.flue());
        if (amount == 0) return FluidStack.EMPTY;
        if (action.execute()) { process.drainFlue(amount); onChange.run(); }
        return new FluidStack(HbmFluids.FLUE.get(), amount);
    }
}
