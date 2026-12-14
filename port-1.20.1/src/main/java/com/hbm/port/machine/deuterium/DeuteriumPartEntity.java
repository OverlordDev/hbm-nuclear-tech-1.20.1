package com.hbm.port.machine.deuterium;

import com.hbm.port.api.energy.IEnergyHandler;
import com.hbm.port.api.fluid.IFluidUser;
import com.hbm.port.energy.IEnergyProxy;
import com.hbm.port.fluid.IFluidProxy;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port cell entity of the deuterium tower and the big tank, the 1.20 replacement for
 * {@code TileEntityProxyCombo}.
 *
 * <p>The tower's original proxies are {@code (false, true, true)} (power and fluid) and the big
 * tank's are {@code (false, false, true)} (fluid only). This single entity offers both proxy
 * interfaces; the big tank core simply is not an {@link IEnergyHandler}, so a cable touching its
 * end cap resolves to nothing, exactly like the original fluid-only proxy. Neither machine had an
 * inventory proxy, so item capabilities are not forwarded.</p>
 */
public class DeuteriumPartEntity extends BlockEntity implements IEnergyProxy, IFluidProxy {
    public DeuteriumPartEntity(BlockPos pos, BlockState state) {
        super(DeuteriumRegistration.DEUTERIUM_PART_ENTITY.get(), pos, state);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof DeuteriumPartBlock)) return null;
        BlockPos core = DeuteriumPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IEnergyHandler getEnergyHandler() {
        return this.core() instanceof IEnergyHandler handler ? handler : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof IFluidUser user ? user : null;
    }
}
