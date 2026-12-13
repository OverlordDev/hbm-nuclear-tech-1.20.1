package com.hbm.port.machine.utilmachines;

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
 * One of the four original {@code TileEntityProxyCombo().fluid()} cells of a smokestack. Resolves to
 * the stack core for the fluid nodespace, so a duct touching any of the four faces subscribes the
 * stack once.
 */
public class ChimneyPartEntity extends BlockEntity implements IFluidProxy {
    public ChimneyPartEntity(BlockPos pos, BlockState state) {
        super(UtilMachinesRegistration.CHIMNEY_PART_ENTITY.get(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null) return null;
        if (!(this.getBlockState().getBlock() instanceof ChimneyPartBlock part)) return null;
        BlockPos core = part.coreOf(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof ChimneyEntity chimney ? chimney : null;
    }
}
