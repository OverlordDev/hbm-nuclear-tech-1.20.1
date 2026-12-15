package com.hbm.port.block.pile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

class Graphite extends Block {
    Graphite() { super(PileRegistration.metal(5)); }

    @Override public int getFireSpreadSpeed(BlockState state, BlockGetter world, BlockPos pos, Direction side) { return 30; }
    @Override public int getFlammability(BlockState state, BlockGetter world, BlockPos pos, Direction side) { return 5; }
}
