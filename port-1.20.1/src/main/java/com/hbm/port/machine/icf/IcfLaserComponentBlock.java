package com.hbm.port.machine.icf;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Port of {@code BlockICFLaserComponent} ({@code ModBlocks.icf_laser_component}), the six parts of
 * the ICF laser array. The original metadata order is the enum order and is kept because the
 * assembly flood fill and the power counts use the ordinal:</p>
 *
 * <ol>
 *   <li>CASING - laser casing,</li>
 *   <li>PORT - energy port,</li>
 *   <li>CELL - laser cell (the only block that continues the chain),</li>
 *   <li>EMITTER - flash tube,</li>
 *   <li>CAPACITOR - capacitor,</li>
 *   <li>TURBO - turbocharger.</li>
 * </ol>
 *
 * <p>The original is a Material.iron block with hardness 5, resistance 60 and the
 * {@code icf_casing}, {@code icf_port}, {@code icf_cell}, {@code icf_emitter},
 * {@code icf_capacitor_side}/{@code _top} and {@code icf_turbocharger} textures. All six values are
 * kept.</p>
 */
public class IcfLaserComponentBlock extends Block {
    public static final int CASING = 0;
    public static final int PORT = 1;
    public static final int CELL = 2;
    public static final int EMITTER = 3;
    public static final int CAPACITOR = 4;
    public static final int TURBO = 5;
    public static final IntegerProperty VARIANT = IntegerProperty.create("variant", 0, 5);

    public IcfLaserComponentBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(VARIANT, CASING));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(VARIANT);
    }
}
