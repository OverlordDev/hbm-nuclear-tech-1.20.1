package com.hbm.port.block.legacy3;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code TileEntityMachineLPW2}: the original core tile entity has no logic or saved data. */
public class Lpw2Entity extends BlockEntity {
    public Lpw2Entity(BlockPos pos, BlockState state) {
        super(Legacy3Registration.LPW2_ENTITY.get(), pos, state);
    }
}
