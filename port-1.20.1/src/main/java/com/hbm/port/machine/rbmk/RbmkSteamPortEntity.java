package com.hbm.port.machine.rbmk;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Common part of the ReaSim water inlet and steam outlet. The original blocks are plain
 * {@code BlockContainer}s with 32,000 mB tanks; the meter-thick port shapes around them are part
 * of the unported fluid-port system, so the single block itself is the connection point here.
 */
public abstract class RbmkSteamPortEntity extends BlockEntity {
    public static final int CAPACITY = 32_000;
    public final HbmFluidTank tank;

    protected RbmkSteamPortEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, HbmFluid fluid) {
        super(type, pos, state);
        this.tank = new HbmFluidTank(fluid, CAPACITY);
    }

    public abstract void serverTick();

    public HbmFluidTank[] getAllTanks() {
        return new HbmFluidTank[] { this.tank };
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        this.tank.writeToNBT(tag, "tank");
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.tank.readFromNBT(tag, "tank");
    }
}
