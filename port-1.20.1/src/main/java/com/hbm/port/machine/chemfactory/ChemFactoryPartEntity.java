package com.hbm.port.machine.chemfactory;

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
 * One of the twenty six original {@code TileEntityProxyDyn().inventory().power().fluid()} port
 * parts of the chemical factory. Both nodespaces resolve it to the core through {@link IFluidProxy}
 * and {@link IEnergyProxy}, so a duct or cable touching any port cell subscribes the machine itself.
 *
 * <p>The original coolant line (the four diagonal cells of the core-level ring) exposed only the
 * water and spent-steam tanks through a delegate; the port exposes the coolant tanks on every port,
 * because the 1.20 nodespaces address the core's tank arrays and not individual port groups. This
 * is the same simplification the chemical plant port uses.</p>
 */
public class ChemFactoryPartEntity extends BlockEntity implements IFluidProxy, IEnergyProxy {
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
}
