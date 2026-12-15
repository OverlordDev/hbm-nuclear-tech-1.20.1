package com.hbm.port.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** {@code BlockMutatorBulkie}: converts solid blocks at or beyond {@code size - 0.5} to the debris state. */
public class BlockMutatorBulkie implements IBlockMutator {
    protected final BlockState debris;

    public BlockMutatorBulkie(BlockState debris) {
        this.debris = debris;
    }

    @Override
    public void mutatePre(ExplosionVNT explosion, BlockState state, BlockPos pos) {
        Level level = explosion.level;
        if (!state.isSolidRender(level, pos)) return;
        Vec3 vec = new Vec3(pos.getX() + 0.5D - explosion.posX, pos.getY() + 0.5D - explosion.posY,
                pos.getZ() + 0.5D - explosion.posZ);
        if (vec.length() >= explosion.size - 0.5D) {
            level.setBlock(pos, debris, 3);
        }
    }

    @Override public void mutatePost(ExplosionVNT explosion, BlockPos pos) { }
}
