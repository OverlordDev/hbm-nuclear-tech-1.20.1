package com.hbm.port.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** {@code com.hbm.explosion.vanillant.interfaces.IDropChanceMutator}. */
public interface IDropChanceMutator {
    float mutateDropChance(ExplosionVNT explosion, BlockState state, BlockPos pos, float chance);
}
