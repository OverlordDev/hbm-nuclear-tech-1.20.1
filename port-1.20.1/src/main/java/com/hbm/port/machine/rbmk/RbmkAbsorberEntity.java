package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code TileEntityRBMKAbsorber}. */
public class RbmkAbsorberEntity extends RbmkColumnEntity {
    public RbmkAbsorberEntity(BlockPos pos, BlockState state) {
        super(RbmkRegistration.RBMK_ABSORBER_ENTITY.get(), pos, state);
    }

    @Override
    public RbmkType getRbmkType() {
        return RbmkType.ABSORBER;
    }

    @Override
    public RbmkColumnType getConsoleType() {
        return RbmkColumnType.ABSORBER;
    }
}
