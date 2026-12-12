package com.hbm.port.machine.workshop;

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
 * One of the original {@code TileEntityProxyCombo().inventory().fluid()} port parts of the rotary
 * furnace. The fluid nodespace resolves it to the core through {@link IFluidProxy}, so a duct
 * touching a port cell subscribes the three tanks of the machine itself. Item handlers are not
 * forwarded by this slice (no port part does that yet); the original per-port slot table is
 * exposed by {@link RotaryFurnaceEntity#getAccessibleSlotsAt(BlockPos)} for documentation.
 */
public class RotaryFurnacePartEntity extends BlockEntity implements IFluidProxy {
    public RotaryFurnacePartEntity(BlockPos pos, BlockState state) {
        super(WorkshopRegistration.ROTARY_FURNACE_PART_ENTITY.get(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof RotaryFurnacePartBlock)) return null;
        BlockPos core = RotaryFurnacePartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof RotaryFurnaceEntity furnace ? furnace : null;
    }
}
