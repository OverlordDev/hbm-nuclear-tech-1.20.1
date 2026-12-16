package com.hbm.port.material.oreworld;

import com.hbm.port.machine.oil.OilRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of the shared {@code com.hbm.blocks.generic.BlockOre} block base: normal rock ore
 * properties (the values live in {@code OreWorldRegistration}) plus the original
 * {@code onNeighborBlockChange} oil-deposit swap: whenever a block below is
 * {@code ore_oil_empty}, this ore turns into another empty deposit and the block below becomes
 * {@code ore_oil}. Drops and fortune are carried by the loot tables.
 */
public class OreWorldBlock extends Block {
    public OreWorldBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos,
            boolean movedByPiston) {
        if (level.isClientSide) return;
        if (level.getBlockState(pos.below()).is(OilRegistration.ORE_OIL_EMPTY.get())) {
            level.setBlock(pos, OilRegistration.ORE_OIL_EMPTY.get().defaultBlockState(), 3);
            level.setBlock(pos.below(), OilRegistration.ORE_OIL.get().defaultBlockState(), 3);
        }
    }
}
