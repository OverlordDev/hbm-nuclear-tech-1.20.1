package com.hbm.port.machine;

import com.hbm.port.HbmPort;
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
 * Port part of the blast furnace multiblock. Capabilities are forwarded to the core, and the
 * fluid nodespace resolves it through {@link IFluidProxy} so all seven port parts subscribe the
 * core once per net, mirroring the original per-tank {@code TilePort} group over the seven
 * {@code BlastFurnaceLayout.ports} positions.
 */
public class BlastFurnacePortEntity extends BlockEntity implements IFluidProxy {
    public BlastFurnacePortEntity(BlockPos pos, BlockState state) { super(HbmPort.BLAST_FURNACE_PORT_ENTITY.get(), pos, state); }
    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }
    @Nullable private BlockEntity core() {
        if (level == null || !(getBlockState().getBlock() instanceof BlastFurnacePartBlock)) return null;
        BlockPos core = BlastFurnacePartBlock.core(worldPosition, getBlockState());
        return level.hasChunkAt(core) ? level.getBlockEntity(core) : null;
    }
    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof BlastFurnaceEntity furnace ? furnace : null;
    }
}
