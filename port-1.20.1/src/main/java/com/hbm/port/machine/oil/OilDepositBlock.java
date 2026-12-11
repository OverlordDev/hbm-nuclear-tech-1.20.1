package com.hbm.port.machine.oil;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.blocks.generic.BlockOre} restricted to {@code ore_oil}.
 *
 * <p>The original drops {@code oil_tar} instead of itself and refuses silk touch; the drop is a
 * 1.20 loot table ({@code data/hbm/loot_tables/blocks/ore_oil.json}) with the vanilla
 * {@code ore_drops} fortune formula, which is the same {@code nextInt(fortune + 2) - 1} rule as
 * {@code BlockOre.quantityDroppedWithBonus}. Silk touch never produces the block because no loot
 * entry references it.</p>
 *
 * <p>{@code BlockOre.onNeighborBlockChange} is kept: when the block below becomes an empty
 * deposit, the two swap so the deposit column sinks by one block. That is the original behaviour
 * that lets a pumped-out deposit collapse into the one above it.</p>
 */
public class OilDepositBlock extends Block {
    public OilDepositBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos, boolean moving) {
        super.neighborChanged(state, level, pos, neighbor, neighborPos, moving);
        if (level.isClientSide) return;
        BlockPos below = pos.below();
        if (level.getBlockState(below).is(OilRegistration.ORE_OIL_EMPTY.get())) {
            level.setBlock(pos, OilRegistration.ORE_OIL_EMPTY.get().defaultBlockState(), 3);
            level.setBlock(below, OilRegistration.ORE_OIL.get().defaultBlockState(), 3);
        }
    }
}
