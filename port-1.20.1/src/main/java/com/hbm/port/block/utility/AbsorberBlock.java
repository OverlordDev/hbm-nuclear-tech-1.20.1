package com.hbm.port.block.utility;

import com.hbm.port.radiation.RadiationData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

final class AbsorberBlock extends Block {
    final float amount;

    AbsorberBlock(float amount) {
        super(Properties.of().strength(5, 10).randomTicks());
        this.amount = amount;
    }

    @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide && !old.is(this)) level.scheduleTick(pos, this, 10);
    }

    @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        RadiationData.decrement(level, pos.getX(), pos.getY(), pos.getZ(), amount);
        level.scheduleTick(pos, this, 10);
    }

    @Override public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        tick(state, level, pos, random);
    }
}
