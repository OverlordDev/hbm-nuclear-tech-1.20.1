package com.hbm.port.machine;

import com.hbm.port.HbmPort;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

public class BlastFurnacePortEntity extends BlockEntity {
    public BlastFurnacePortEntity(BlockPos pos, BlockState state) { super(HbmPort.BLAST_FURNACE_PORT_ENTITY.get(), pos, state); }
    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && level != null && getBlockState().getBlock() instanceof BlastFurnacePartBlock) {
            BlockPos core = BlastFurnacePartBlock.core(worldPosition, getBlockState());
            if (level.hasChunkAt(core) && level.getBlockEntity(core) instanceof BlastFurnaceEntity furnace)
                return furnace.getCapability(capability, side);
        }
        return super.getCapability(capability, side);
    }
}
