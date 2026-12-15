package com.hbm.port.block.radio;

import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code com.hbm.blocks.generic.LogicBlockInvis}. */
public class LogicBlockInvis extends LogicBlock {
    LogicBlockInvis(Properties properties) {
        super(properties);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
}
