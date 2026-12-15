package com.hbm.port.block.plants;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;

final class BlockTallPlant extends BlockNTMFlower {
    static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

    BlockTallPlant(Properties properties, Stage stage) {
        super(properties, stage);
        registerDefaultState(defaultBlockState().setValue(HALF, DoubleBlockHalf.LOWER));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HALF);
    }

    private static boolean upper(BlockState state) { return state.getValue(HALF) == DoubleBlockHalf.UPPER; }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos above = context.getClickedPos().above();
        return !context.getLevel().isOutsideBuildHeight(above) && context.getLevel().isEmptyBlock(above) ? defaultBlockState() : null;
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity entity, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), UPDATE_CLIENTS);
    }

    @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return upper(state) ? level.getBlockState(pos.below()) == defaultBlockState() : super.canSurvive(state, level, pos);
    }

    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!state.canSurvive(level, pos)) {
            level.destroyBlock(pos, !upper(state));
        } else if (!upper(state) && level.getBlockState(pos.above()) != state.setValue(HALF, DoubleBlockHalf.UPPER)) {
            level.setBlockAndUpdate(pos, (stage == Stage.TALL_WEED ? Stage.WEED : Stage.CD0).state());
        }
    }

    @Override public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockState top = level.getBlockState(pos.above());
        if (!upper(state) && top.is(this)) {
            if (player.isCreative()) level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), UPDATE_CLIENTS);
            else dropResources(top, level, pos.above());
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (upper(state)) return;
        if (stage == Stage.TALL_WEED && BlockDeadPlant.polluted(level.getBlockState(pos.below()))) {
            level.setBlockAndUpdate(pos, PlantsRegistration.block("plant_dead_bigflower").defaultBlockState());
        } else super.randomTick(state, level, pos, random);
    }

    @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, boolean client) {
        BlockPos base = upper(state) ? pos.below() : pos;
        return (stage == Stage.CD2 || stage == Stage.CD3 && BlockDeadPlant.polluted(level.getBlockState(base.below())))
                && watered(level, base);
    }

    @Override public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        BlockPos base = upper(state) ? pos.below() : pos;
        if (stage == Stage.CD2) grow(level, base, Stage.CD3);
        if (stage == Stage.CD3) {
            grow(level, base, Stage.CD4);
            level.setBlockAndUpdate(base.below(), Blocks.DIRT.defaultBlockState());
        }
    }

    static void grow(ServerLevel level, BlockPos base, Stage stage) {
        // Install both halves before neighbor callbacks can interpret the transition as a cut.
        BlockState lower = stage.state();
        level.setBlock(base.above(), lower.setValue(HALF, DoubleBlockHalf.UPPER), UPDATE_CLIENTS);
        level.setBlockAndUpdate(base, lower);
        level.updateNeighborsAt(base.above(), lower.getBlock());
    }
}
