package com.hbm.port.machine.chemfactory;

import com.hbm.port.api.energy.IEnergyHandler;
import com.hbm.port.api.fluid.IFluidUser;
import com.hbm.port.api.tile.IConditionalItemAccess;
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
 * One of the twenty six original {@code TileEntityProxyDyn().inventory().power().fluid()} port
 * parts of the chemical factory. Network participation no longer runs through this part: the core
 * owns {@code TilePort} nodes on the original port cells (including the coolant delegate line), so
 * this part is {@link IPortManaged} and the nodespace neighbour scan skips it. Capability lookups
 * still forward to the core, and item access through a part cell answers the core's conditional
 * per-cell slots.</p>
 */
public class ChemFactoryPartEntity extends BlockEntity implements IFluidProxy, IEnergyProxy, IPortManaged, IConditionalItemAccess {
    public ChemFactoryPartEntity(BlockPos pos, BlockState state) {
        super(ChemFactoryRegistration.partEntityType(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof ChemFactoryPartBlock)) return null;
        BlockPos core = ChemFactoryPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof ChemFactoryEntity factory ? factory : null;
    }

    @Override @Nullable public IEnergyHandler getEnergyHandler() {
        return this.core() instanceof ChemFactoryEntity factory ? factory : null;
    }

    /** Conditional item access: the core answers per interacting cell, the part is the cell. */
    @Override public int[] getAccessibleSlotsFromSide(BlockPos from, Direction side) {
        return this.core() instanceof ChemFactoryEntity factory
                ? factory.getAccessibleSlotsFromSide(this.worldPosition, side) : new int[0];
    }
}
