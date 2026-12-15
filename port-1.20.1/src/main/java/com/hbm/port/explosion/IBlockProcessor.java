package com.hbm.port.explosion;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** {@code com.hbm.explosion.vanillant.interfaces.IBlockProcessor}. */
public interface IBlockProcessor {
    void process(ExplosionVNT explosion, Level level, double x, double y, double z, Set<BlockPos> affectedBlocks);
}
