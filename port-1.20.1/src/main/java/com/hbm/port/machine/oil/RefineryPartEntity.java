package com.hbm.port.machine.oil;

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
 * One of the four original {@code TileEntityProxyCombo(false, true, true).fluid().power().inventory()}
 * port parts of the refinery. Both nodespaces resolve it to the core through {@link IFluidProxy} and
 * {@link IEnergyProxy}, so a duct or cable touching any corner subscribes the machine itself and the
 * identity sets keep it in exactly once per net.
 *
 * <p>The original {@code inventory()} flag only made the part answer {@code IInventory}; the port's
 * oil machines do not expose an item capability at all, so there is nothing to forward here.</p>
 */
public class RefineryPartEntity extends BlockEntity implements IFluidProxy, IEnergyProxy {
    public RefineryPartEntity(BlockPos pos, BlockState state) {
        super(RefineryRegistration.MACHINE_REFINERY_PORT_ENTITY.get(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof RefineryPartBlock)) return null;
        BlockPos core = RefineryPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof RefineryEntity refinery ? refinery : null;
    }

    @Override @Nullable public IEnergyHandler getEnergyHandler() {
        return this.core() instanceof RefineryEntity refinery ? refinery : null;
    }
}
