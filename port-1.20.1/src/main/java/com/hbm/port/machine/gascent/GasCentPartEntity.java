package com.hbm.port.machine.gascent;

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
 * One of the three original {@code TileEntityProxyCombo(false, true, true)} parts of the gas
 * centrifuge. Both nodespaces resolve it to the core through {@link IFluidProxy} and
 * {@link IEnergyProxy}, so a duct or cable touching the upper column subscribes the machine
 * itself; the original proxy had exactly the power and fluid delegates and no inventory.
 */
public class GasCentPartEntity extends BlockEntity implements IFluidProxy, IEnergyProxy {
    public GasCentPartEntity(BlockPos pos, BlockState state) {
        super(GasCentRegistration.MACHINE_GAS_CENT_PART_ENTITY.get(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof GasCentPartBlock)) return null;
        BlockPos core = GasCentPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof GasCentEntity gasCent ? gasCent : null;
    }

    @Override @Nullable public IEnergyHandler getEnergyHandler() {
        return this.core() instanceof GasCentEntity gasCent ? gasCent : null;
    }
}
