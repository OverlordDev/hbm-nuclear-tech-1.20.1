package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code TileEntityRBMKReflector}. */
public class RbmkReflectorEntity extends RbmkColumnEntity {
    public RbmkReflectorEntity(BlockPos pos, BlockState state) {
        super(RbmkRegistration.RBMK_REFLECTOR_ENTITY.get(), pos, state);
    }

    @Override
    public RbmkType getRbmkType() {
        return RbmkType.REFLECTOR;
    }

    @Override
    public RbmkColumnType getConsoleType() {
        return RbmkColumnType.REFLECTOR;
    }
}
