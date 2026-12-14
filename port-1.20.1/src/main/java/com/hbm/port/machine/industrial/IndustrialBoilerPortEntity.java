package com.hbm.port.machine.industrial;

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
 * Port part of the industrial boiler: the counterpart of the original
 * {@code TileEntityProxyCombo().fluid()} at the five {@code getPorts()} positions.
 *
 * <p>Fluid nodespace resolves it through {@link IFluidProxy} before subscribing, so all five ports
 * subscribe the same core and the identity sets keep it in exactly once per net. Only the five port
 * cells have this block entity; the other 39 shells have no block entity and therefore cannot be
 * used as a fluid connection.</p>
 */
public class IndustrialBoilerPortEntity extends BlockEntity implements IFluidProxy {
    public IndustrialBoilerPortEntity(BlockPos pos, BlockState state) {
        super(IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER_PORT_ENTITY, pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof IndustrialBoilerPartBlock)) return null;
        BlockPos core = IndustrialBoilerPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof IndustrialBoilerEntity boiler ? boiler : null;
    }
}
