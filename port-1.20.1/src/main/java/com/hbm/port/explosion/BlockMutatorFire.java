package com.hbm.port.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;

/** {@code BlockMutatorFire}: a third of the cleared floor spots catch fire. */
public class BlockMutatorFire implements IBlockMutator {
    @Override public void mutatePre(ExplosionVNT explosion, BlockState state, BlockPos pos) { }

    @Override
    public void mutatePost(ExplosionVNT explosion, BlockPos pos) {
        Level level = explosion.level;
        BlockState below = level.getBlockState(pos.below());
        if (level.getBlockState(pos).isAir() && below.isSolidRender(level, pos.below())
                && level.random.nextInt(3) == 0) {
            level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
        }
    }
}
