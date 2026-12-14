package com.hbm.port.machine.ammopress;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

/** Port of the inventory proxy that every original ammo press dummy carried. */
public class AmmoPressPartEntity extends BlockEntity {
    public AmmoPressPartEntity(BlockPos pos, BlockState state) { super(AmmoPressRegistration.AMMO_PRESS_PART_ENTITY.get(), pos, state); }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (level != null) {
            BlockPos core = AmmoPressPartBlock.core(worldPosition, getBlockState());
            if (level.getBlockEntity(core) instanceof AmmoPressEntity press) return press.getCapability(capability, side);
        }
        return super.getCapability(capability, side);
    }
}
