package com.hbm.port.block.plants;

import com.hbm.port.block.deco.DecoRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

final class BlockDeadPlant extends Block {
    BlockDeadPlant(Properties properties) { super(properties); }

    static boolean polluted(BlockState soil) {
        return soil.is(DecoRegistration.DIRT_DEAD.get()) || soil.is(DecoRegistration.DIRT_OILY.get());
    }

    static boolean soil(BlockState soil) {
        return soil.is(Blocks.GRASS_BLOCK) || soil.is(Blocks.DIRT) || polluted(soil);
    }

    @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return soil(below) || below.is(DecoRegistration.WASTE_EARTH.get());
    }

    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!state.canSurvive(level, pos)) level.setBlock(pos, Blocks.AIR.defaultBlockState(), UPDATE_CLIENTS);
    }
}
