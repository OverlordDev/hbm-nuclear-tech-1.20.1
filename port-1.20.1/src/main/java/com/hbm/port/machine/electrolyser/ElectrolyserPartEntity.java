package com.hbm.port.machine.electrolyser;

import com.hbm.port.api.energy.IEnergyHandler;
import com.hbm.port.api.fluid.IFluidUser;
import com.hbm.port.energy.IEnergyProxy;
import com.hbm.port.fluid.IFluidProxy;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

/**
 * One of the eleven original {@code TileEntityProxyCombo().inventory().power().fluid()} port
 * parts of the electrolyser. Both nodespaces resolve it to the core through {@link IFluidProxy}
 * and {@link IEnergyProxy}, so a duct or cable touching a port subscribes the machine itself.
 */
public class ElectrolyserPartEntity extends BlockEntity implements IFluidProxy, IEnergyProxy {
    public ElectrolyserPartEntity(BlockPos pos, BlockState state) {
        super(ElectrolyserRegistration.MACHINE_ELECTROLYSER_PART_ENTITY.get(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof ElectrolyserPartBlock)) return null;
        BlockPos core = ElectrolyserPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof ElectrolyserEntity electrolyser ? electrolyser : null;
    }

    @Override @Nullable public IEnergyHandler getEnergyHandler() {
        return this.core() instanceof ElectrolyserEntity electrolyser ? electrolyser : null;
    }
}
