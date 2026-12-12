package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code TileEntityRBMKModerator}. */
public class RbmkModeratorEntity extends RbmkColumnEntity {
    public RbmkModeratorEntity(BlockPos pos, BlockState state) {
        super(RbmkRegistration.RBMK_MODERATOR_ENTITY.get(), pos, state);
    }

    @Override
    public RbmkType getRbmkType() {
        return RbmkType.MODERATOR;
    }

    @Override
    public RbmkColumnType getConsoleType() {
        return RbmkColumnType.MODERATOR;
    }
}
