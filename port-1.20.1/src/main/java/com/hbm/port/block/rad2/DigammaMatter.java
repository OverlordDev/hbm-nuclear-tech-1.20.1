package com.hbm.port.block.rad2;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code com.hbm.blocks.bomb.DigammaMatter} ({@code digamma_matter}): unbreakable,
 * resistance 18000000, Material.portal, no collision, non-opaque, metadata-backed age 0..15.
 *
 * <p>{@code onBlockAdded} schedules an update 10 + random(40) ticks later using the original
 * static {@link Random}. On update metadata >= 7 removes the block and stops; otherwise the block
 * removes itself and replaces every neighbor at Manhattan distance 1 or 2 that is not already
 * digamma matter with the same block at age + 1 (the original also scheduled each new block
 * through its block-added hook). The shape is re-randomized on every query exactly like
 * {@code setBlockBoundsBasedOnState}: each of the six bounds is either {@code rand(9)/16} or
 * {@code 1 - rand(9)/16} in original argument order.</p>
 */
final class DigammaMatter extends Block {
    static final IntegerProperty AGE = BlockStateProperties.AGE_15;
    private static final Random RANDOM = new Random();

    DigammaMatter(Properties properties) { super(properties); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        float pixel = 0.0625F;
        float minX = RANDOM.nextInt(9) * pixel;
        float minY = RANDOM.nextInt(9) * pixel;
        float minZ = RANDOM.nextInt(9) * pixel;
        float maxX = 1.0F - RANDOM.nextInt(9) * pixel;
        float maxY = 1.0F - RANDOM.nextInt(9) * pixel;
        float maxZ = 1.0F - RANDOM.nextInt(9) * pixel;
        return Shapes.box(minX, minY, minZ, maxX, maxY, maxZ);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide) level.scheduleTick(pos, this, 10 + RANDOM.nextInt(40));
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int age = state.getValue(AGE);
        level.removeBlock(pos, false);
        if (age >= 7) return;
        BlockState next = state.setValue(AGE, age + 1);
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
            int distance = Math.abs(x) + Math.abs(y) + Math.abs(z);
            if (distance == 0 || distance == 3) continue;
            BlockPos target = pos.offset(x, y, z);
            if (!level.getBlockState(target).is(this)) level.setBlockAndUpdate(target, next);
        }
    }
}
