package com.hbm.port.machine.welder;

import com.hbm.port.api.energy.IEnergyHandler;
import com.hbm.port.api.fluid.IFluidUser;
import com.hbm.port.energy.IEnergyProxy;
import com.hbm.port.fluid.IFluidProxy;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

/**
 * One of the five original {@code TileEntityProxyCombo().inventory().power().fluid()} port parts
 * of the arc welder. Both nodespaces resolve it to the core through {@link IFluidProxy} and
 * {@link IEnergyProxy}, so a duct or cable touching any ground cell subscribes the machine itself.
 * Item access at the shells is not forwarded by this slice; see {@code merge/welder/NOTES.md}.
 */
public class ArcWelderPartEntity extends BlockEntity implements IFluidProxy, IEnergyProxy {
    public ArcWelderPartEntity(BlockPos pos, BlockState state) {
        super(WelderRegistration.MACHINE_ARC_WELDER_PART_ENTITY.get(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof ArcWelderPartBlock)) return null;
        BlockPos core = ArcWelderPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof ArcWelderEntity welder ? welder : null;
    }

    @Override @Nullable public IEnergyHandler getEnergyHandler() {
        return this.core() instanceof ArcWelderEntity welder ? welder : null;
    }
}
