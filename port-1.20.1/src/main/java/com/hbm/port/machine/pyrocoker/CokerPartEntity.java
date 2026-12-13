package com.hbm.port.machine.pyrocoker;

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
 * One of the four original {@code TileEntityProxyCombo(false, true, true).inventory().fluid()} port
 * parts of the coker, which {@code MachineCoker.createNewTileEntity} creates for
 * {@code meta >= extra}. The fluid nodespace resolves it to the core through {@link IFluidProxy}.
 * The coker consumes heat from the block below, not from the network, so there is no energy proxy.
 */
public class CokerPartEntity extends BlockEntity implements IFluidProxy {
    public CokerPartEntity(BlockPos pos, BlockState state) {
        super(PyroCokerRegistration.MACHINE_COKER_PORT_ENTITY.get(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof CokerPartBlock)) return null;
        BlockPos core = CokerPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof CokerEntity coker ? coker : null;
    }
}
