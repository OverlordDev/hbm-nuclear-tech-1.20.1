package com.hbm.port.block.rad2;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code com.hbm.blocks.bomb.DigammaFlame} ({@code fire_digamma}): Material.fire,
 * hardness 0, resistance 150, light 15, no collision, non-collidable, no drops, must stand on a
 * sturdy top face and breaks on a neighbor update when that support is gone.
 *
 * <p>Every entity collision calls {@code ContaminationUtil.contaminate(entity, DIGAMMA, DIGAMMA,
 * 0.05F)} for living entities, which {@link Digamma#contaminate} implements. The original
 * selection bounds were the default full cube even though the collision box and ray collision
 * were absent, so the port keeps the default shape with {@code noCollission()}.</p>
 */
final class DigammaFlame extends Block {
    static final float DOSE = 0.05F;

    DigammaFlame(Properties properties) { super(properties); }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from,
            boolean moving) {
        if (!level.isClientSide && !state.canSurvive(level, pos)) level.removeBlock(pos, false);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof LivingEntity living)) return;
        Digamma.contaminate(living, DOSE);
    }
}
