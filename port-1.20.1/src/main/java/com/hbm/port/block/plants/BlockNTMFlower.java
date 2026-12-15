package com.hbm.port.block.plants;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.PlantType;

class BlockNTMFlower extends Block implements IPlantable, BonemealableBlock {
    enum Stage {
        FOXGLOVE("plant_flower"), TOBACCO("plant_flower_tobacco"), NIGHTSHADE("plant_flower_nightshade"),
        WEED("plant_flower_weed"), CD0("plant_flower_cd0"), CD1("plant_flower_cd1"),
        TALL_WEED("plant_tall"), CD2("plant_tall_cd2"), CD3("plant_tall_cd3"), CD4("plant_tall_cd4");

        final String id;
        final boolean tall;

        Stage(String id) {
            this.id = id;
            tall = id.startsWith("plant_tall");
        }

        BlockState state() { return PlantsRegistration.block(id).defaultBlockState(); }
    }

    final Stage stage;

    BlockNTMFlower(Properties properties, Stage stage) {
        super(properties);
        this.stage = stage;
    }

    @Override public PlantType getPlantType(BlockGetter level, BlockPos pos) { return PlantType.PLAINS; }
    @Override public BlockState getPlant(BlockGetter level, BlockPos pos) { return defaultBlockState(); }

    @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState soil = level.getBlockState(pos.below());
        return BlockDeadPlant.soil(soil) || soil.is(Blocks.FARMLAND);
    }

    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!state.canSurvive(level, pos)) level.destroyBlock(pos, true);
    }

    static boolean watered(LevelReader level, BlockPos pos) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(pos.below().relative(d)).is(Blocks.WATER)) return true;
        }
        return false;
    }

    @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, boolean client) {
        if ((stage == Stage.CD0 || stage == Stage.CD1) && !watered(level, pos)) return false;
        return (stage != Stage.WEED && stage != Stage.CD1) || level.isEmptyBlock(pos.above());
    }

    @Override public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return switch (stage) {
            case FOXGLOVE, TOBACCO, NIGHTSHADE, CD3 -> true;
            default -> random.nextFloat() < 0.33F;
        };
    }

    @Override public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (stage == Stage.FOXGLOVE || stage == Stage.TOBACCO || stage == Stage.NIGHTSHADE) return;
        if (isValidBonemealTarget(level, pos, state, false) && isBonemealSuccess(level, random, pos, state)
                && random.nextInt(3) == 0) performBonemeal(level, random, pos, state);
    }

    @Override public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        switch (stage) {
            case WEED -> {
                if (BlockDeadPlant.polluted(level.getBlockState(pos.below()))) {
                    level.setBlockAndUpdate(pos, PlantsRegistration.block("plant_dead").defaultBlockState());
                } else BlockTallPlant.grow(level, pos, Stage.TALL_WEED);
            }
            case CD0 -> level.setBlockAndUpdate(pos, Stage.CD1.state());
            case CD1 -> BlockTallPlant.grow(level, pos, Stage.CD2);
            default -> dropResources(state, level, pos);
        }
    }
}
