package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code TileEntityRBMKBlank}. */
public class RbmkBlankEntity extends RbmkColumnEntity {
    public RbmkBlankEntity(BlockPos pos, BlockState state) {
        super(RbmkRegistration.RBMK_BLANK_ENTITY.get(), pos, state);
    }

    @Override
    public RbmkType getRbmkType() {
        return RbmkType.OTHER;
    }

    @Override
    public RbmkColumnType getConsoleType() {
        return RbmkColumnType.BLANK;
    }
}
