package com.hbm.port.machine.excavator;

import net.minecraft.world.level.block.Block;

/**
 * Port of {@code com.hbm.blocks.generic.BlockNoDrop} as used by {@code ModBlocks.barricade}: a
 * {@code Material.sand} block with hardness 1 and resistance 2.5 that drops nothing. It has no
 * recipe and no creative-tab entry in the original (creative tab {@code null}); the excavator's
 * walling mode is the only way to place it. Registered with {@code noLootTable()}, which is the
 * 1.20 equivalent of {@code getItemDropped} returning null.
 */
public class BarricadeBlock extends Block {
    public BarricadeBlock(Properties properties) {
        super(properties);
    }
}
