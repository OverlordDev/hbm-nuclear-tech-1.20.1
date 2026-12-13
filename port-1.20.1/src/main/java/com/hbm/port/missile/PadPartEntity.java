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
 * Proxy cell of the large and rusted launch pads, the port of the original
 * {@code TileEntityProxyCombo} created for every non-core cell of both pads.
 *
 * <p>Forge capabilities are forwarded directly to the core and the nodespace energy/fluid proxies
 * resolve to it, so a cable or duct touching any cell of the 9 x 9 or 3 x 3 footprint behaves
 * exactly like the original proxy.</p>
 */
public class PadPartEntity extends BlockEntity implements IFluidProxy, IEnergyProxy {
    public PadPartEntity(BlockPos pos, BlockState state) {
        super(Missile3Registration.PAD_PART_ENTITY.get(), pos, state);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable
    private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof PadPartBlock)) return null;
        BlockPos core = PadPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof IFluidUser user ? user : null;
    }

    @Override @Nullable public IEnergyHandler getEnergyHandler() {
        return this.core() instanceof IEnergyHandler handler ? handler : null;
    }
}
