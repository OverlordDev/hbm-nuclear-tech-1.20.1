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
 * One of the six port cells of the catalytic reformer: the counterpart of the original
 * {@code TileEntityProxyCombo().fluid().power()}. Both nodespaces resolve it to the core through
 * {@link IFluidProxy} and {@link IEnergyProxy}, so a duct or cable touching any port subscribes the
 * machine exactly once per net.
 */
public class ReformerPartEntity extends BlockEntity implements IFluidProxy, IEnergyProxy {
    public ReformerPartEntity(BlockPos pos, BlockState state) {
        super(TurbineReformerRegistration.MACHINE_CATALYTIC_REFORMER_PORT_ENTITY.get(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof ReformerPartBlock)) return null;
        BlockPos core = ReformerPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof ReformerEntity reformer ? reformer : null;
    }

    @Override @Nullable public IEnergyHandler getEnergyHandler() {
        return this.core() instanceof ReformerEntity reformer ? reformer : null;
    }
}
