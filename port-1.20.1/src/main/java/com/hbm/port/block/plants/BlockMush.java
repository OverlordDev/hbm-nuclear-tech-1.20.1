package com.hbm.port.block.plants;

import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.block.radiation.RadiationBlocksRegistration;
import com.hbm.port.config.HbmConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.PlantType;

final class BlockMush extends Block implements IPlantable, BonemealableBlock {
    private static final VoxelShape SHAPE = Shapes.box(0.3F, 0, 0.3F, 0.7F, 0.4F, 0.7F);

    BlockMush(Properties properties) { super(properties); }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override public PlantType getPlantType(BlockGetter level, BlockPos pos) { return PlantType.CAVE; }
    @Override public BlockState getPlant(BlockGetter level, BlockPos pos) { return defaultBlockState(); }

    static boolean waste(BlockState soil) {
        return soil.is(DecoRegistration.WASTE_EARTH.get()) || soil.is(DecoRegistration.WASTE_MYCELIUM.get())
                || soil.is(RadiationBlocksRegistration.ORE.get()) || soil.is(RadiationBlocksRegistration.RED_ORE.get())
                || soil.is(RadiationBlocksRegistration.WASTE.get()) || soil.is(RadiationBlocksRegistration.PAINTED.get())
                || soil.is(RadiationBlocksRegistration.VITRIFIED.get());
    }

    @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState soil = level.getBlockState(pos.below());
        return pos.getY() >= level.getMinBuildHeight() && pos.getY() < level.getMaxBuildHeight()
                && (soil.canSustainPlant(level, pos.below(), Direction.UP, this) || waste(soil));
    }

    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!state.canSurvive(level, pos)) level.destroyBlock(pos, true);
    }

    @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, boolean client) {
        return state.canSurvive(level, pos);
    }

    @Override public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return random.nextFloat() < 0.4D;
    }

    @Override public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        level.removeBlock(pos, false);
        BlockState cap = PlantsRegistration.block("mush_block").defaultBlockState();
        BlockState stem = PlantsRegistration.block("mush_block_stem").defaultBlockState();
        int[] radii = {1, -1, -1, 1, -1, 2, 4, 4, 4, 3, 1};
        for (int y = 0; y < radii.length; y++) {
            int r = radii[y];
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) level.setBlockAndUpdate(pos.offset(x, y, z), cap);
            }
        }
        for (int y = 0; y < 8; y++) level.setBlockAndUpdate(pos.above(y), stem);
    }

    @Override public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.canSurvive(level, pos)) level.destroyBlock(pos, true);
        // GeneralConfig.enableMyceliumSpread: the central hbm.toml value, or the plants slice's own
        // hbm-plants.toml value (both default false; the merge may drop the slice-local one).
        if ((PlantsRegistration.MYCELIUM.get() || HbmConfig.enableMyceliumSpread()) && level.getBlockState(pos.below()).is(DecoRegistration.WASTE_EARTH.get())
                && random.nextInt(5) == 0) {
            level.setBlockAndUpdate(pos.below(), DecoRegistration.WASTE_MYCELIUM.get().defaultBlockState());
        }
        if (random.nextInt(25) != 0) return;
        // BlockMush.updateTick deliberately preserved here, including its Y/Z transposition.
        BlockPos origin = new BlockPos(pos.getX(), pos.getZ(), pos.getY());
        int remaining = 3;
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(-4, -1, -4), origin.offset(4, 1, 4))) {
            if (level.getBlockState(p).is(this) && --remaining == 0) return;
        }
        for (int i = 0; i <= 4; i++) {
            BlockPos next = origin.offset(random.nextInt(5) - 2, random.nextInt(2) - random.nextInt(2), random.nextInt(5) - 2);
            if (level.isEmptyBlock(next) && waste(level.getBlockState(next.below()))) {
                if (i == 4) level.setBlock(next, state, UPDATE_CLIENTS);
                origin = next;
            }
        }
    }
}
