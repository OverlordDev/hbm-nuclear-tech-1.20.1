package com.hbm.port.fluid;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

/**
 * Port of {@code com.hbm.inventory.fluid.tank.FluidTank} without the GUI/loading-handler parts.
 *
 * <p>A tank stores one {@link HbmFluid}, an int amount and the network pressure bucket (0..5).
 * The original lets {@code setFill} store any int and only clamps when reading NBT; the port
 * clamps on every write to {@code [0, max]} as required by the stage-1 contract. All callers of
 * the transfer algorithm pass non-negative values already, so behaviour is unchanged.</p>
 *
 * <p>NBT: the original writes {@code <prefix>}, {@code <prefix>_max}, {@code <prefix>_type} and
 * {@code <prefix>_p}. Those overloads are kept. The no-prefix overloads use the fixed keys
 * {@code Fill}, {@code Max}, {@code Type}, {@code P} for block entities that only own one tank.</p>
 */
public class HbmFluidTank {
    public static final HbmFluidTank[] EMPTY_ARRAY = new HbmFluidTank[0];

    protected HbmFluid type;
    protected int fluid;
    protected int maxFluid;
    protected int pressure = 0;

    public HbmFluidTank(HbmFluid type, int maxFluid) {
        this.type = type == null ? HbmFluids.NONE : type;
        this.maxFluid = maxFluid;
    }

    /** {@code FluidTank.withPressure}: changing the pressure voids the tank, like the original. */
    public HbmFluidTank withPressure(int pressure) {
        if (this.pressure != pressure) this.setFill(0);
        this.pressure = pressure;
        return this;
    }

    public void setFill(int fill) {
        this.fluid = Mth.clamp(fill, 0, this.maxFluid);
    }

    public void setTankType(HbmFluid type) {
        if (type == null) type = HbmFluids.NONE;
        if (this.type == type) return;
        this.type = type;
        this.setFill(0);
    }

    public void resetTank() {
        this.type = HbmFluids.NONE;
        this.fluid = 0;
        this.pressure = 0;
    }

    public HbmFluid getTankType() {
        return this.type;
    }

    public int getFill() {
        return this.fluid;
    }

    public int getMaxFill() {
        return this.maxFluid;
    }

    public int getPressure() {
        return this.pressure;
    }

    /** {@code FluidTank.changeTankSize}: shrinks the contents and returns the voided amount. */
    public int changeTankSize(int size) {
        this.maxFluid = size;
        if (this.fluid > this.maxFluid) {
            int difference = this.fluid - this.maxFluid;
            this.fluid = this.maxFluid;
            return difference;
        }
        return 0;
    }

    /** Original prefix scheme: {@code prefix}, {@code prefix_max}, {@code prefix_type}, {@code prefix_p}. */
    public void writeToNBT(CompoundTag nbt, String prefix) {
        nbt.putInt(prefix, this.fluid);
        nbt.putInt(prefix + "_max", this.maxFluid);
        nbt.putInt(prefix + "_type", this.type.getId());
        nbt.putShort(prefix + "_p", (short) this.pressure);
    }

    public void readFromNBT(CompoundTag nbt, String prefix) {
        this.fluid = nbt.getInt(prefix);
        int max = nbt.getInt(prefix + "_max");
        if (max > 0) this.maxFluid = max;
        this.fluid = Mth.clamp(this.fluid, 0, this.maxFluid);

        String name = nbt.getString(prefix + "_type");
        this.type = name.isEmpty() ? HbmFluids.fromId(nbt.getInt(prefix + "_type")) : HbmFluids.fromName(name);
        this.pressure = nbt.getShort(prefix + "_p");
    }

    /** Single-tank scheme: {@code Fill}, {@code Max}, {@code Type}, {@code P}. */
    public void writeToNBT(CompoundTag nbt) {
        nbt.putInt("Fill", this.fluid);
        nbt.putInt("Max", this.maxFluid);
        nbt.putInt("Type", this.type.getId());
        nbt.putShort("P", (short) this.pressure);
    }

    public void readFromNBT(CompoundTag nbt) {
        this.fluid = nbt.getInt("Fill");
        int max = nbt.getInt("Max");
        if (max > 0) this.maxFluid = max;
        this.fluid = Mth.clamp(this.fluid, 0, this.maxFluid);

        String name = nbt.getString("Type");
        this.type = name.isEmpty() ? HbmFluids.fromId(nbt.getInt("Type")) : HbmFluids.fromName(name);
        this.pressure = nbt.getShort("P");
    }
}
