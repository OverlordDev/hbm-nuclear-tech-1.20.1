package com.hbm.port.machine.converters;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraftforge.energy.EnergyStorage;

/**
 * Port of the 1.7.10 CoFH {@code cofh.api.energy.EnergyStorage} as used by the two HE/RF converters.
 *
 * <p>The original converters construct {@code new EnergyStorage(1_000_000, 1_000_000, 1_000_000)} and
 * call {@code setEnergyStored} in their tick, a setter Forge's {@link EnergyStorage} no longer has.
 * This subclass restores it and adds the original NBT layout: a single integer under the key
 * {@code Energy}, written and read by {@code readFromNBT}/{@code writeToNBT}.</p>
 */
public class ConverterEnergyStorage extends EnergyStorage {
    public ConverterEnergyStorage(int capacity, int maxReceive, int maxExtract) {
        super(capacity, maxReceive, maxExtract);
    }

    /** {@code EnergyStorage.getMaxExtract}: the CoFH getter Forge's class no longer exposes. */
    public int getMaxExtract() {
        return this.maxExtract;
    }

    /** {@code EnergyStorage.setEnergyStored}: clamps to the capacity, like the CoFH setter. */
    public void setEnergyStored(int energy) {
        this.energy = Mth.clamp(energy, 0, this.capacity);
    }

    /** {@code EnergyStorage.readFromNBT}: the original key is {@code Energy}. */
    public void readFromNBT(CompoundTag tag) {
        this.setEnergyStored(tag.getInt("Energy"));
    }

    /** {@code EnergyStorage.writeToNBT}: the original key is {@code Energy}. */
    public void writeToNBT(CompoundTag tag) {
        tag.putInt("Energy", this.getEnergyStored());
    }
}
