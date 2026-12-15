package com.hbm.port.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * {@code BlockMutatorBalefire}: a third of the cleared floor spots become balefire. The state is
 * supplied by the caller (the registered {@code hbm:balefire} block).
 */
public class BlockMutatorBalefire implements IBlockMutator {
    protected final BlockState balefire;

    public BlockMutatorBalefire(BlockState balefire) {
        this.balefire = balefire;
    }

    @Override public void mutatePre(ExplosionVNT explosion, BlockState state, BlockPos pos) { }

    @Override
    public void mutatePost(ExplosionVNT explosion, BlockPos pos) {
        Level level = explosion.level;
        BlockState below = level.getBlockState(pos.below());
        if (level.getBlockState(pos).isAir() && below.isSolidRender(level, pos.below())
                && level.random.nextInt(3) == 0) {
            level.setBlock(pos, balefire, 3);
        }
    }
}
