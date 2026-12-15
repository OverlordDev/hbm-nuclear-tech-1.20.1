package com.hbm.port.machine.cyclotron;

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
 * One of the sixteen original {@code TileEntityProxyCombo().inventory().power().fluid()} port
 * parts of the PUREX. Network participation runs through the core's {@code TilePort} nodes on
 * the ring cells, so this part is {@link IPortManaged} and the nodespace neighbour scan skips it;
 * capability lookups still forward to the core.
 */
public class PurexPartEntity extends BlockEntity implements IFluidProxy, IEnergyProxy, IPortManaged {
    public PurexPartEntity(BlockPos pos, BlockState state) {
        super(CyclotronRegistration.MACHINE_PUREX_PART_ENTITY.get(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof PurexPartBlock)) return null;
        BlockPos core = PurexPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof PurexEntity purex ? purex : null;
    }

    @Override @Nullable public IEnergyHandler getEnergyHandler() {
        return this.core() instanceof PurexEntity purex ? purex : null;
    }
}
