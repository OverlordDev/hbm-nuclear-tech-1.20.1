package com.hbm.port.machine.turbinereformer;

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
 * One of the three port cells of the large steam turbine: the counterpart of the original
 * {@code TileEntityProxyCombo(false, true, true)} created by {@code makeExtra} at the cells of
 * {@code TileEntityMachineLargeTurbine.getPorts()}.
 *
 * <p>Fluid nodespace resolves it through {@link IFluidProxy} and power nodespace through
 * {@link IEnergyProxy} before subscribing, so a duct or cable touching any port subscribes the core
 * exactly once. The original tile does not restrict {@code canConnect}, so every side is a valid
 * fluid and energy face.</p>
 */
public class LargeTurbinePartEntity extends BlockEntity implements IFluidProxy, IEnergyProxy {
    public LargeTurbinePartEntity(BlockPos pos, BlockState state) {
        super(TurbineReformerRegistration.MACHINE_LARGE_TURBINE_PORT_ENTITY.get(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof LargeTurbinePartBlock)) return null;
        BlockPos core = LargeTurbinePartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof LargeTurbineEntity turbine ? turbine : null;
    }

    @Override @Nullable public IEnergyHandler getEnergyHandler() {
        return this.core() instanceof LargeTurbineEntity turbine ? turbine : null;
    }
}
