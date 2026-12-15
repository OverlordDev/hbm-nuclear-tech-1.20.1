package com.hbm.port.block.legacy3;

import com.hbm.port.api.energy.IEnergyHandler;
import net.minecraftforge.energy.IEnergyStorage;

/** Forge {@link IEnergyStorage} view over a port long-based {@link IEnergyHandler}. */
final class Legacy3EnergyStorage implements IEnergyStorage {
    private final IEnergyHandler handler;
    private final boolean receive;
    private final boolean extract;

    Legacy3EnergyStorage(IEnergyHandler handler, boolean receive, boolean extract) {
        this.handler = handler;
        this.receive = receive;
        this.extract = extract;
    }

    private int cap(long value) {
        return (int) Math.min(Math.max(value, 0L), Integer.MAX_VALUE);
    }

    @Override public int receiveEnergy(int maxReceive, boolean simulate) {
        if (!this.receive || maxReceive <= 0) return 0;
        long free = Math.max(this.handler.getMaxPower() - this.handler.getPower(), 0L);
        int accepted = (int) Math.min(Math.max(maxReceive, 0), Math.min(free, Integer.MAX_VALUE));
        if (!simulate && accepted > 0) this.handler.setPower(this.handler.getPower() + accepted);
        return accepted;
    }

    @Override public int extractEnergy(int maxExtract, boolean simulate) {
        if (!this.extract || maxExtract <= 0) return 0;
        int taken = (int) Math.min(Math.max(maxExtract, 0), Math.min(Math.max(this.handler.getPower(), 0L), Integer.MAX_VALUE));
        if (!simulate && taken > 0) this.handler.setPower(this.handler.getPower() - taken);
        return taken;
    }

    @Override public int getEnergyStored() { return this.cap(this.handler.getPower()); }
    @Override public int getMaxEnergyStored() { return this.cap(this.handler.getMaxPower()); }
    @Override public boolean canExtract() { return this.extract; }
    @Override public boolean canReceive() { return this.receive; }
}
