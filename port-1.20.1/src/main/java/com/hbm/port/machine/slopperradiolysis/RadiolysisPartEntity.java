package com.hbm.port.machine.slopperradiolysis;

import com.hbm.port.api.energy.IEnergyHandler;
import com.hbm.port.api.fluid.IFluidUser;
import com.hbm.port.api.tile.IPortManaged;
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
 * One of the four original {@code TileEntityProxyCombo(true, true, true)} port cells of the
 * radiolysis chamber. Fluid and power resolve to the core through their proxy interfaces and the
 * item capability is forwarded to the core inventory.
 */
public class RadiolysisPartEntity extends BlockEntity implements IFluidProxy, IEnergyProxy, IPortManaged {
    public RadiolysisPartEntity(BlockPos pos, BlockState state) {
        super(SlopperRadiolysisRegistration.RADIOLYSIS_PART_ENTITY.get(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof RadiolysisPartBlock)) return null;
        BlockPos core = RadiolysisPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof RadiolysisEntity radiolysis ? radiolysis : null;
    }

    @Override @Nullable public IEnergyHandler getEnergyHandler() {
        return this.core() instanceof RadiolysisEntity radiolysis ? radiolysis : null;
    }
}
