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
 * One of the sixteen original {@code TileEntityProxyCombo().inventory().fluid()} port cells of the
 * combination oven. Both the item handler and the fluid node resolve to the core: the item
 * capability is forwarded verbatim and {@link IFluidProxy} lets the fluid nodespace subscribe the
 * oven itself, so all rim cells together count as one machine per net.
 */
public class CombinationOvenPartEntity extends BlockEntity implements IFluidProxy {
    public CombinationOvenPartEntity(BlockPos pos, BlockState state) {
        super(UtilMachinesRegistration.FURNACE_COMBINATION_PART_ENTITY.get(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null) return null;
        if (!(this.getBlockState().getBlock() instanceof CombinationOvenPartBlock part)) return null;
        BlockPos core = part.coreOf(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof CombinationOvenEntity oven ? oven : null;
    }
}
