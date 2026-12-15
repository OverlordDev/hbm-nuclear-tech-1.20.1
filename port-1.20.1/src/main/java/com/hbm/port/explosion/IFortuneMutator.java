package com.hbm.port.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** {@code com.hbm.explosion.vanillant.interfaces.IFortuneMutator}. */
public interface IFortuneMutator {
    int mutateFortune(ExplosionVNT explosion, BlockState state, BlockPos pos);
}
