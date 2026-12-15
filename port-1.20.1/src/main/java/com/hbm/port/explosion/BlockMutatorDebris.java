package com.hbm.port.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * {@code BlockMutatorDebris}: fills a cleared spot with the debris block when any neighbour is a
 * solid normal cube that is not already the debris block. The state is supplied by the caller
 * (the original volcanic lava block has no registered port block; callers pass their substitute).
 */
public class BlockMutatorDebris implements IBlockMutator {
    protected final BlockState debris;

    public BlockMutatorDebris(BlockState debris) {
        this.debris = debris;
    }

    @Override public void mutatePre(ExplosionVNT explosion, BlockState state, BlockPos pos) { }

    @Override
    public void mutatePost(ExplosionVNT explosion, BlockPos pos) {
        Level level = explosion.level;
        for (Direction direction : Direction.values()) {
            BlockPos neighbour = pos.relative(direction);
            BlockState state = level.getBlockState(neighbour);
            if (state.isSolidRender(level, neighbour) && state != debris) {
                level.setBlock(pos, debris, 3);
                return;
            }
        }
    }
}
