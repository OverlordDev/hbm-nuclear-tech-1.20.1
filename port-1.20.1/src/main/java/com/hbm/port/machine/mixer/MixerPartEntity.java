package com.hbm.port.machine.mixer;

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
 * The original {@code TileEntityProxyCombo().inventory().power().fluid()} port part of the top
 * mixer shell. Both nodespaces resolve it to the core through {@link IFluidProxy} and
 * {@link IEnergyProxy}, so a duct or cable touching the top cell subscribes the machine itself.
 */
public class MixerPartEntity extends BlockEntity implements IFluidProxy, IEnergyProxy {
    public MixerPartEntity(BlockPos pos, BlockState state) {
        super(MixerRegistration.MACHINE_MIXER_PART_ENTITY.get(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof MixerPartBlock)) return null;
        BlockPos core = MixerPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof MixerEntity mixer ? mixer : null;
    }

    @Override @Nullable public IEnergyHandler getEnergyHandler() {
        return this.core() instanceof MixerEntity mixer ? mixer : null;
    }
}
