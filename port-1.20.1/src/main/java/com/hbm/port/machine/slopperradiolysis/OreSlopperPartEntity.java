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
 * One of the eight original {@code TileEntityProxyCombo().inventory().power().fluid()} cells of the
 * ore slopper. Both nodespaces resolve it to the core through {@link IFluidProxy} and
 * {@link IEnergyProxy}, and the item capability is forwarded so a hopper or pipe touching a port
 * reaches the core inventory.
 */
public class OreSlopperPartEntity extends BlockEntity implements IFluidProxy, IEnergyProxy, IPortManaged {
    public OreSlopperPartEntity(BlockPos pos, BlockState state) {
        super(SlopperRadiolysisRegistration.ORE_SLOPPER_PART_ENTITY.get(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof OreSlopperPartBlock)) return null;
        BlockPos core = OreSlopperPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof OreSlopperEntity slopper ? slopper : null;
    }

    @Override @Nullable public IEnergyHandler getEnergyHandler() {
        return this.core() instanceof OreSlopperEntity slopper ? slopper : null;
    }
}
