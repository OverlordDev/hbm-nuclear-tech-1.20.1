package com.hbm.port.explosion;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** {@code com.hbm.explosion.vanillant.interfaces.IBlockAllocator}; {@code ChunkPosition} becomes {@link BlockPos}. */
public interface IBlockAllocator {
    Set<BlockPos> allocate(ExplosionVNT explosion, Level level, double x, double y, double z, float size);
}
