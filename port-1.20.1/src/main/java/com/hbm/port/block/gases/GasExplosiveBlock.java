package com.hbm.port.block.gases;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Port of {@code BlockGasExplosive}: identical to flammable gas, except that
 * {@code combust} calls {@code world.newExplosion(null, x+0.5, y+0.5, z+0.5, 3F, true, false)}.
 * In 1.7.10 {@code isSmoking=false} disabled the block-destruction pass while keeping entity
 * damage and fire placement, which is {@code Level.explode(..., 3F, true, NONE)} in 1.20.1.
 */
public class GasExplosiveBlock extends GasFlammableBlock {
    public GasExplosiveBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void combust(Level level, BlockPos pos) {
        super.combust(level, pos);
        level.explode(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 3F, true,
                Level.ExplosionInteraction.NONE);
    }
}
