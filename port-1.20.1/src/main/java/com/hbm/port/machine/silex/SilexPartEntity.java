package com.hbm.port.machine.silex;

import com.hbm.port.api.fluid.IFluidUser;
import com.hbm.port.fluid.IFluidProxy;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

/**
 * One of the 26 original {@code TileEntityProxyCombo(true, false, true)} dummies of the SILEX.
 * The fluid nodespace resolves it to the core through {@link IFluidProxy}; the core's
 * {@code canConnect} keeps the two lateral middle cells as the only usable ports.
 */
public class SilexPartEntity extends BlockEntity implements IFluidProxy {
    public SilexPartEntity(BlockPos pos, BlockState state) {
        super(SilexRegistration.MACHINE_SILEX_PART_ENTITY.get(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof SilexPartBlock)) return null;
        BlockPos core = SilexPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof SilexEntity silex ? silex : null;
    }
}
