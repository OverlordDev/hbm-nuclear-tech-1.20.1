package com.hbm.port.machine.gascent;

import com.hbm.port.machine.gascent.GasCentrifugeRecipes.PseudoFluidType;
import net.minecraft.nbt.CompoundTag;

/**
 * Port of the inner class {@code TileEntityMachineGasCent.PseudoFluidTank}. A pseudo-fluid tank
 * stores a {@link PseudoFluidType}, an int amount and a capacity, and is deliberately not an
 * {@code HbmFluidTank}: it never joins the UNINOS network and its fill is not clamped, exactly
 * like the original. All transfer calls are already bounded by the caller.
 *
 * <p>NBT keeps the original three keys per tank: {@code <prefix>}, {@code <prefix>_max} and
 * {@code <prefix>_type}, where the type is stored by its constant name. A missing or unknown name
 * reads back as {@link PseudoFluidType#NONE}, and a stored max of zero keeps the constructed
 * capacity.</p>
 */
public class PseudoFluidTank {
    private PseudoFluidType type;
    private int fluid;
    private int maxFluid;

    public PseudoFluidTank(PseudoFluidType type, int maxFluid) {
        this.type = type;
        this.maxFluid = maxFluid;
    }

    public void setFill(int fill) {
        this.fluid = fill;
    }

    /** A type change voids the tank; a {@code null} type becomes {@link PseudoFluidType#NONE}. */
    public void setTankType(PseudoFluidType type) {
        if (this.type == type) return;
        this.type = type == null ? PseudoFluidType.NONE : type;
        this.setFill(0);
    }

    public PseudoFluidType getTankType() {
        return this.type;
    }

    public int getFill() {
        return this.fluid;
    }

    public int getMaxFill() {
        return this.maxFluid;
    }

    /** Called by the entity to save the fill state under its original prefix. */
    public void writeToNBT(CompoundTag nbt, String prefix) {
        nbt.putInt(prefix, this.fluid);
        nbt.putInt(prefix + "_max", this.maxFluid);
        nbt.putString(prefix + "_type", this.type.name);
    }

    /** Called by the entity to load the fill state under its original prefix. */
    public void readFromNBT(CompoundTag nbt, String prefix) {
        this.fluid = nbt.getInt(prefix);
        int max = nbt.getInt(prefix + "_max");
        if (max > 0) this.maxFluid = max;
        PseudoFluidType loaded = PseudoFluidType.types.get(nbt.getString(prefix + "_type"));
        this.type = loaded == null ? PseudoFluidType.NONE : loaded;
    }
}
