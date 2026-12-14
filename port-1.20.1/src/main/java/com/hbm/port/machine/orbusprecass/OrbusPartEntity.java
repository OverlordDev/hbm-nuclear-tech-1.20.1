package com.hbm.port.machine.orbusprecass;

import com.hbm.port.api.fluid.IFluidUser;
import com.hbm.port.fluid.IFluidProxy;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fluid-facing block entity of an Orbus shell cell. Every shell position resolves to the core, so
 * a duct touching any outer face of the 4 x 5 x 4 volume subscribes the hidden core once per net,
 * the same {@link IFluidProxy} contract the ported machine tank uses.
 */
public class OrbusPartEntity extends BlockEntity implements IFluidProxy {
    public OrbusPartEntity(BlockPos pos, BlockState state) {
        super(OrbusPrecassRegistration.ORBUS_PART_ENTITY.get(), pos, state);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof OrbusPartBlock)) return null;
        BlockPos core = OrbusPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof OrbusEntity orbus ? orbus : null;
    }
}
