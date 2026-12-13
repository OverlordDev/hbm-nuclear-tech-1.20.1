package com.hbm.port.block.bomb;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code com.hbm.blocks.bomb.BlockPlasticExplosive}: the two plastic-explosive blocks
 * {@code block_c4} and {@code block_semtex}. Both are hardness 2, resistance 2, metal step sound,
 * with a directional front texture and a 20 block {@code ExplosionVNT} that destroys blocks without
 * drops but deals the standard entity damage.
 *
 * <p>The original had no explicit block removal in {@code explode()}; the block is destroyed by its
 * own blast, which spawns a zero-fuse primed entity through {@code BlockDetonatable}, so a triggered
 * plastic block produces its main blast and the original follow-up pop on the next tick. That quirk
 * is kept.</p>
 */
public class PlasticExplosiveBlock extends HorizontalDirectionalBlock implements BombBlock, ExplosiveBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final float BLAST_RADIUS = 20F;
    public static final int BLAST_RESOLUTION = 16;

    public PlasticExplosiveBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
            BlockPos fromPos, boolean isMoving) {
        if (!level.isClientSide && level.hasNeighborSignal(pos)) this.explode(level, pos);
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        BombExplosion.standard(level, null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                BLAST_RADIUS, BLAST_RESOLUTION, BombExplosion.DropMode.NONE, true, false, 0);
        return BombReturnCode.DETONATED;
    }

    @Override
    public void explodeEntity(Level level, double x, double y, double z, PrimedExplosiveEntity entity) {
        this.explode(level, BlockPos.containing(x, y, z));
    }

    @Override
    public void onBlownUp(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide) return;
        PrimedExplosiveEntity entity = new PrimedExplosiveEntity(level, pos.getX() + 0.5D,
                pos.getY() + 0.5D, pos.getZ() + 0.5D, null, this);
        entity.fuse = 0;
        entity.detonateOnCollision = false;
        level.addFreshEntity(entity);
    }

    @Override
    public void wasExploded(Level level, BlockPos pos, Explosion explosion) {
        this.onBlownUp(level, pos, level.getBlockState(pos));
    }

    @Override
    public boolean dropFromExplosion(Explosion explosion) { return false; }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return Shapes.block();
    }
}
