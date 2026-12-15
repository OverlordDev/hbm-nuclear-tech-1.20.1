package com.hbm.port.block.machines5;

import com.hbm.port.energy.IEnergyProxy;
import com.hbm.port.fluid.IFluidProxy;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class MachinePort extends BlockEntity implements IFluidProxy, IEnergyProxy {
    MachinePort(BlockPos pos, BlockState state) { super(Machines5Registration.PORT.get(), pos, state); }

    @Override public MachineEntity getFluidCore() {
        var block = (MachineBlock) getBlockState().getBlock();
        return level == null || isRemoved() ? null : block.root(level, worldPosition, getBlockState());
    }

    @Override public MachineEntity getEnergyHandler() {
        return getBlockState().is(Machines5Registration.VACUUM.get()) ? getFluidCore() : null;
    }
}
