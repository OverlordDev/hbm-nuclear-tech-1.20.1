package com.hbm.port.machine.solar;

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
 * Top-centre part of the solar boiler: the counterpart of the original
 * {@code TileEntityProxyCombo(false, false, true)} created by {@code makeExtra} at
 * {@code (x, y + 2, z)}. Fluid nodespace resolves it through {@link IFluidProxy} before
 * subscribing, so a duct touching the upper port subscribes the core boiler and not the part.
 */
public class SolarBoilerPortEntity extends BlockEntity implements IFluidProxy {
    public SolarBoilerPortEntity(BlockPos pos, BlockState state) {
        super(SolarRegistration.MACHINE_SOLAR_BOILER_PORT_ENTITY.get(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof SolarBoilerPartBlock)) return null;
        BlockPos core = SolarBoilerPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof SolarBoilerEntity boiler ? boiler : null;
    }
}
