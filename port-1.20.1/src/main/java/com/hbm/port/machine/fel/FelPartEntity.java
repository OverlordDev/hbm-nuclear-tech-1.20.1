package com.hbm.port.machine.fel;

import com.hbm.port.api.energy.IEnergyHandler;
import com.hbm.port.energy.IEnergyProxy;
import com.hbm.port.machine.silex.SilexRegistration;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

/**
 * The single original {@code TileEntityProxyEnergy} dummy of the FEL: the back middle cell. The
 * energy nodespace resolves it to the core through {@link IEnergyProxy}, so a cable touching the
 * back end subscribes the FEL itself.
 */
public class FelPartEntity extends BlockEntity implements IEnergyProxy {
    public FelPartEntity(BlockPos pos, BlockState state) {
        super(SilexRegistration.MACHINE_FEL_PART_ENTITY.get(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof FelPartBlock)) return null;
        BlockPos core = FelPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IEnergyHandler getEnergyHandler() {
        return this.core() instanceof FelEntity fel ? fel : null;
    }
}
