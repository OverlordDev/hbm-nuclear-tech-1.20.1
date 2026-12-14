package com.hbm.port.machine.icf;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Port of {@code BlockICFComponent} ({@code ModBlocks.icf_component}), the five component variants
 * of the ICF containment vessel.
 *
 * <p>1.7.10 metadata: 0 base scaffold, 1 containment vessel wall, 2 welded wall, 3 casing,
 * 4 riveted casing. The two upgrades of {@code BlockToolConversion} need a bismoid bronze cast
 * plate plus a blowtorch (1 -> 2) and a steel cast plate plus four dura bolts (3 -> 4); none of
 * those ingredients exist in the port, so the variants are creative-only and no conversion is
 * registered. The block itself is the original Material.iron block, hardness 5, resistance 60.</p>
 */
public class IcfComponentBlock extends Block {
    public static final IntegerProperty VARIANT = IntegerProperty.create("variant", 0, 4);

    public IcfComponentBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(VARIANT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(VARIANT);
    }
}
