package com.hbm.port.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** {@code com.hbm.explosion.vanillant.interfaces.IBlockMutator}. */
public interface IBlockMutator {
    void mutatePre(ExplosionVNT explosion, BlockState state, BlockPos pos);
    void mutatePost(ExplosionVNT explosion, BlockPos pos);
}
