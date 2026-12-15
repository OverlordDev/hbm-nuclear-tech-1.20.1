package com.hbm.port.item.deton;

import com.hbm.port.block.bomb.BombBlock;
import com.hbm.port.block.bomb.ExplosiveBlock;
import com.hbm.port.block.bomb.PrimedExplosiveEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shared behaviour of {@code det_cord} ({@code DetCord}) and {@code det_charge}
 * ({@code ExplosiveCharge}): both extend {@code BlockDetonatable(material, 0, 0, 0, false, false)}
 * in the original, so a neighbouring redstone signal explodes them, being caught in another
 * explosion spawns a zero-fuse primed entity, and they never drop from explosions.
 */
public abstract class DetExplosiveBlock extends Block implements BombBlock, ExplosiveBlock {
    /** {@code BlockDetonatable.popFuse} for both blocks: instant chain detonation. */
    public static final int POP_FUSE = 0;

    protected DetExplosiveBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
            BlockPos fromPos, boolean isMoving) {
        if (!level.isClientSide && level.hasNeighborSignal(pos)) explode(level, pos);
    }

    @Override
    public void onBlownUp(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide) return;
        PrimedExplosiveEntity entity = new PrimedExplosiveEntity(level, pos.getX() + 0.5D,
                pos.getY() + 0.5D, pos.getZ() + 0.5D, null, this);
        entity.fuse = POP_FUSE <= 0 ? 0 : level.random.nextInt(POP_FUSE) + POP_FUSE / 2;
        entity.detonateOnCollision = false;
        level.addFreshEntity(entity);
    }

    @Override
    public void wasExploded(Level level, BlockPos pos, Explosion explosion) {
        if (level.isClientSide) return;
        PrimedExplosiveEntity entity = new PrimedExplosiveEntity(level, pos.getX() + 0.5D,
                pos.getY() + 0.5D, pos.getZ() + 0.5D,
                explosion == null ? null : explosion.getIndirectSourceEntity(), this);
        entity.fuse = POP_FUSE <= 0 ? 0 : level.random.nextInt(POP_FUSE) + POP_FUSE / 2;
        entity.detonateOnCollision = false;
        level.addFreshEntity(entity);
    }

    @Override
    public boolean dropFromExplosion(Explosion explosion) {
        return false;
    }
}
