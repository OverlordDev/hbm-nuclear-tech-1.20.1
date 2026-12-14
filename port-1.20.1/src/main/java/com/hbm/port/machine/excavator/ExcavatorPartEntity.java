package com.hbm.port.machine.excavator;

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
 * One port cell of the excavator, the original
 * {@code TileEntityProxyCombo().power().fluid()}. Both nodespaces resolve the proxy to its core, so
 * a cable or duct touching a port subscribes the machine itself exactly once.
 */
public class ExcavatorPartEntity extends BlockEntity implements IFluidProxy, IEnergyProxy {
    public ExcavatorPartEntity(BlockPos pos, BlockState state) {
        super(ExcavatorRegistration.MACHINE_EXCAVATOR_PORT_ENTITY.get(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof ExcavatorPartBlock)) return null;
        BlockPos core = ExcavatorPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof IFluidUser user ? user : null;
    }

    @Override @Nullable public IEnergyHandler getEnergyHandler() {
        return this.core() instanceof IEnergyHandler handler ? handler : null;
    }
}
