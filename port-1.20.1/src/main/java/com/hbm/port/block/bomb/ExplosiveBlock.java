package com.hbm.port.block.bomb;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Marker of the 1.7.10 {@code BlockDetonatable} family, used by {@link BombExplosion} in place of
 * {@code Block.onBlockDestroyedByExplosion}. {@code wasExploded} covers vanilla explosions; this
 * hook covers the ported {@code ExplosionNT}/{@code ExplosionVNT} path, which has no vanilla
 * {@code Explosion} object to pass.
 */
public interface ExplosiveBlock {
    void onBlownUp(Level level, BlockPos pos, BlockState state);
}
