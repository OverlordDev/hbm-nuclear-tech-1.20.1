package com.hbm.port.block.deco4;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

final class LightstoneSlab extends SlabBlock {
    private final Supplier<Block> pair;

    LightstoneSlab(Properties properties, Supplier<Block> pair) {
        super(properties);
        this.pair = pair;
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state.getValue(TYPE) == SlabType.DOUBLE ? pair.get().defaultBlockState() : state.setValue(WATERLOGGED, false);
    }

    @Override public boolean canPlaceLiquid(BlockGetter level, BlockPos pos, BlockState state, net.minecraft.world.level.material.Fluid fluid) {
        return false;
    }

    static final class Double extends Block {
        private final Supplier<Block> single;

        Double(Properties properties, Supplier<Block> single) {
            super(properties);
            this.single = single;
        }

        @Override public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
            return new ItemStack(single.get());
        }
    }
}
