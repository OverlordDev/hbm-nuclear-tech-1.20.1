package com.hbm.port.machine.fluidutil;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityMachinePumpSteam}: a 1,000 mB/tick groundwater pump that consumes
 * 100 mB of steam and produces 1 mB of spent steam per operation, with a 100,000 mB water tank, a
 * 1,000 mB steam tank and a 10 mB spent-steam tank.
 */
public class SteamPumpEntity extends PumpEntity {
    /** The model reaches outside the core cell. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    /** {@code steam = new FluidTank(Fluids.STEAM, 1_000)}. */
    public static final int STEAM_CAPACITY = 1_000;
    /** {@code lps = new FluidTank(Fluids.SPENTSTEAM, 10)}. */
    public static final int SPENT_STEAM_CAPACITY = 10;
    /** {@code steam.getFill() >= 100}. */
    public static final int STEAM_PER_OPERATION = 100;
    /** {@code lps.setFill(lps.getFill() + 1)}. */
    public static final int SPENT_STEAM_PER_OPERATION = 1;
    /** {@code water = new FluidTank(Fluids.WATER, steamSpeed * 100)}. */
    public static final int WATER_CAPACITY = PumpEntity.steamSpeed * 100;

    public final HbmFluidTank steam = new HbmFluidTank(HbmFluids.STEAM, STEAM_CAPACITY);
    public final HbmFluidTank lps = new HbmFluidTank(HbmFluids.SPENTSTEAM, SPENT_STEAM_CAPACITY);

    public SteamPumpEntity(BlockPos pos, BlockState state) {
        super(FluidUtilRegistration.PUMP_STEAM_ENTITY.get(), pos, state, WATER_CAPACITY);
    }

    @Override protected boolean canOperate() {
        return this.steam.getFill() >= STEAM_PER_OPERATION
                && this.lps.getMaxFill() - this.lps.getFill() > 0
                && this.water.getFill() < this.water.getMaxFill();
    }

    @Override protected void operate() {
        this.steam.setFill(this.steam.getFill() - STEAM_PER_OPERATION);
        this.lps.setFill(this.lps.getFill() + SPENT_STEAM_PER_OPERATION);
        this.water.setFill(Math.min(this.water.getFill() + steamSpeed, this.water.getMaxFill()));
    }

    @Override public boolean canConnect(HbmFluid type, Direction side) {
        return side != null && (type == HbmFluids.WATER || type == HbmFluids.STEAM || type == HbmFluids.SPENTSTEAM);
    }

    @Override public HbmFluidTank[] getAllTanks() { return new HbmFluidTank[]{this.water, this.steam, this.lps}; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.water, this.lps}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.steam}; }

    @Override protected void readExtra(CompoundTag tag) {
        this.steam.readFromNBT(tag, "steam");
        this.lps.readFromNBT(tag, "lps");
    }

    @Override protected void writeExtra(CompoundTag tag) {
        this.steam.writeToNBT(tag, "steam");
        this.lps.writeToNBT(tag, "lps");
    }
}
