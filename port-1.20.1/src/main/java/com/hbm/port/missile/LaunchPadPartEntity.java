package com.hbm.port.missile;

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
 * Port of the {@code TileEntityProxyCombo().inventory().power().fluid()} cells of the original
 * launch pad. The energy and fluid nodespaces resolve this part to the core through
 * {@link IEnergyProxy}/{@link IFluidProxy}, and Forge capabilities (items, future fluid handler)
 * are forwarded directly, so every side of the 3 x 3 pad behaves like the original proxy.
 */
public class LaunchPadPartEntity extends BlockEntity implements IFluidProxy, IEnergyProxy {
    public LaunchPadPartEntity(BlockPos pos, BlockState state) {
        super(MissileRegistration.LAUNCH_PAD_PART_ENTITY.get(), pos, state);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable
    private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof LaunchPadPartBlock)) return null;
        BlockPos core = LaunchPadPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() { return this.core() instanceof LaunchPadEntity pad ? pad : null; }
    @Override @Nullable public IEnergyHandler getEnergyHandler() { return this.core() instanceof LaunchPadEntity pad ? pad : null; }
}
