package com.hbm.port.machine.zirnox;

import com.hbm.port.api.fluid.IFluidUser;
import com.hbm.port.fluid.IFluidProxy;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port part of the ZIRNOX reactor: the 1.20 counterpart of the fluid side of
 * {@code TileEntityProxyCombo} at the original {@code getAllPorts} cells.
 *
 * <p>Fluid nodespace resolves it through {@link IFluidProxy} before subscribing, so the four
 * lateral ports touching the same net subscribe the core exactly once.</p>
 */
public class ZirnoxPortEntity extends BlockEntity implements IFluidProxy {
    public ZirnoxPortEntity(BlockPos pos, BlockState state) {
        super(ZirnoxRegistration.MACHINE_ZIRNOX_PORT_ENTITY.get(), pos, state);
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        BlockEntity core = this.core();
        return core instanceof ZirnoxEntity zirnox ? zirnox : null;
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof ZirnoxPartBlock)) return null;
        BlockPos core = ZirnoxPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }
}
