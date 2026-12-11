package com.hbm.port.machine.storage;

import com.hbm.port.api.fluid.IFluidUser;
import com.hbm.port.fluid.IFluidProxy;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fluid-facing block entity of a machine tank shell part. Every one of the 44 shell positions
 * resolves to the core, so a duct touching any outer face of the 5 x 3 x 3 volume subscribes the
 * hidden core exactly once per net. This is the same {@link IFluidProxy} contract the blast
 * furnace and sawmill use; the tank has no separate {@code TilePort} layer.
 */
public class MachineFluidTankPartEntity extends BlockEntity implements IFluidProxy {
    public MachineFluidTankPartEntity(BlockPos pos, BlockState state) {
        super(TankRegistration.MACHINE_FLUIDTANK_PART_ENTITY.get(), pos, state);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof MachineFluidTankPartBlock)) return null;
        BlockPos core = MachineFluidTankPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof MachineFluidTankEntity tank ? tank : null;
    }
}
