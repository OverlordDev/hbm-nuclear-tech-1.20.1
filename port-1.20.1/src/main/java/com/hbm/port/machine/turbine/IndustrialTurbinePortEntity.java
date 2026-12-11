package com.hbm.port.machine.turbine;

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
 * Port part of the industrial steam turbine: the counterpart of the original
 * {@code TileEntityProxyCombo().fluid().power()} at the seven {@code getAllPorts} positions.
 *
 * <p>Fluid nodespace resolves it through {@link IFluidProxy} and power nodespace through
 * {@link IEnergyProxy} before subscribing, so several ports touching the same net all subscribe
 * the core exactly once. Only the seven port cells have this block entity; the other 55 shells
 * have none and cannot be used as a connection.</p>
 */
public class IndustrialTurbinePortEntity extends BlockEntity implements IFluidProxy, IEnergyProxy {
    public IndustrialTurbinePortEntity(BlockPos pos, BlockState state) {
        super(TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE_PORT_ENTITY.get(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof IndustrialTurbinePartBlock)) return null;
        BlockPos core = IndustrialTurbinePartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof IndustrialTurbineEntity turbine ? turbine : null;
    }

    @Override @Nullable public IEnergyHandler getEnergyHandler() {
        return this.core() instanceof IndustrialTurbineEntity turbine ? turbine : null;
    }
}
