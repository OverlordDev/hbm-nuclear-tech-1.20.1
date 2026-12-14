package com.hbm.port.machine.annihilator;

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
 * One of the three original {@code TileEntityProxyCombo().inventory().fluid()} cells. Both the item
 * capability and the fluid nodespace resolve the part to the core, so a duct or hopper touching the
 * front face addresses the core's eleven slots and its 2,500,000 mB tank.
 *
 * <p>The annihilator has no energy connection; {@code MachineAnnihilator.createNewTileEntity} only
 * ever created inventory/fluid proxies for the {@code makeExtra} cells.</p>
 */
public class AnnihilatorPartEntity extends BlockEntity implements IFluidProxy {
    public AnnihilatorPartEntity(BlockPos pos, BlockState state) {
        super(AnnihilatorRegistration.MACHINE_ANNIHILATOR_PART_ENTITY.get(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof AnnihilatorPartBlock)) return null;
        BlockPos core = AnnihilatorPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof AnnihilatorEntity annihilator ? annihilator : null;
    }
}
