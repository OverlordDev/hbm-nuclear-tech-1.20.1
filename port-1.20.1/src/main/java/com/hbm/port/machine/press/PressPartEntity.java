package com.hbm.port.machine.press;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

/** Port of the inventory proxy that every dummy of the original press carried. */
public class PressPartEntity extends BlockEntity {
    public PressPartEntity(BlockPos pos, BlockState state) { super(PressRegistration.PRESS_PART_ENTITY.get(), pos, state); }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (level != null) {
            BlockPos core = PressPartBlock.core(worldPosition, getBlockState());
            if (level.getBlockEntity(core) instanceof PressEntity press) return press.getCapability(capability, side);
        }
        return super.getCapability(capability, side);
    }
}
