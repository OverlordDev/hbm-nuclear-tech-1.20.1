package com.hbm.port.machine.fluidutil;

import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityMachinePumpElectric}: a 10,000 mB/tick groundwater pump with a 10,000
 * HE buffer, 1,000 HE per operation and a 1,000,000 mB water tank.
 */
public class ElectricPumpEntity extends PumpEntity implements IEnergyReceiver {
    /** The model reaches outside the core cell. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    /** {@code TileEntityMachinePumpElectric.maxPower}. */
    public static final long MAX_POWER = 10_000L;
    /** {@code power -= 1_000} per operation. */
    public static final int POWER_PER_OPERATION = 1_000;
    /** {@code water = new FluidTank(Fluids.WATER, electricSpeed * 100)}. */
    public static final int WATER_CAPACITY = PumpEntity.electricSpeed * 100;

    public long power;

    public ElectricPumpEntity(BlockPos pos, BlockState state) {
        super(FluidUtilRegistration.PUMP_ELECTRIC_ENTITY.get(), pos, state, WATER_CAPACITY);
    }

    @Override protected boolean canOperate() {
        return this.power >= POWER_PER_OPERATION && this.water.getFill() < this.water.getMaxFill();
    }

    @Override protected void operate() {
        this.power -= POWER_PER_OPERATION;
        this.water.setFill(Math.min(this.water.getFill() + electricSpeed, this.water.getMaxFill()));
    }

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return MAX_POWER; }

    /** The electric pump only owns the water tank; the original proxy has no steam tanks. */
    @Override public boolean canConnect(HbmFluid type, Direction side) {
        return side != null && type == HbmFluids.WATER;
    }

    @Override public HbmFluidTank[] getAllTanks() { return new HbmFluidTank[]{this.water}; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.water}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return HbmFluidTank.EMPTY_ARRAY; }

    @Override protected void readExtra(CompoundTag tag) {
        this.power = tag.getLong("power");
    }

    @Override protected void writeExtra(CompoundTag tag) {
        tag.putLong("power", this.power);
    }
}
