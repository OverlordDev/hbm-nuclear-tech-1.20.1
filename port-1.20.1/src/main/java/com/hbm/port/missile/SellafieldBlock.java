package com.hbm.port.missile;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Port of {@code BlockSellafieldSlaked} restricted to the part the test missile converts terrain
 * into: a stone-like block with the original 0..12 char value. The original chose one of thirteen
 * textures from the metadata; this port keeps the value in the block state and uses the single
 * {@code sellafield_slaked} texture for every stage, because the model/atlas variants are cosmetic.
 *
 * <p>The original {@code BlockSellafieldSlaked} also had no radiation of its own; the radiation
 * came from separate sellafield source blocks, so nothing is lost here.</p>
 */
public class SellafieldBlock extends Block {
    public static final IntegerProperty CHAR = IntegerProperty.create("char", 0, 12);

    public SellafieldBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(CHAR, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CHAR);
    }
}
