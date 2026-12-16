package com.hbm.port.explosion;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * {@code BlockAllocatorBulkie}: rays run to {@code size}; a solid block whose explosion resistance
 * exceeds {@code maximum} stops the ray. Air positions are allocated too, for the post mutators.
 */
public class BlockAllocatorBulkie implements IBlockAllocator {
    protected double maximum;
    protected int resolution;

    public BlockAllocatorBulkie(double maximum) {
        this(maximum, 16);
    }

    public BlockAllocatorBulkie(double maximum, int resolution) {
        this.maximum = maximum;
        this.resolution = resolution;
    }

    @Override
    public Set<BlockPos> allocate(ExplosionVNT explosion, Level level, double x, double y, double z, float size) {
        Set<BlockPos> affectedBlocks = new HashSet<>();
        for (int i = 0; i < resolution; i++) {
            for (int j = 0; j < resolution; j++) {
                for (int k = 0; k < resolution; k++) {
                    if (i != 0 && i != resolution - 1 && j != 0 && j != resolution - 1
                            && k != 0 && k != resolution - 1) continue;
                    double d0 = (float) i / (resolution - 1F) * 2F - 1F;
                    double d1 = (float) j / (resolution - 1F) * 2F - 1F;
                    double d2 = (float) k / (resolution - 1F) * 2F - 1F;
                    double d3 = Math.sqrt(d0 * d0 + d1 * d1 + d2 * d2);
                    d0 /= d3;
                    d1 /= d3;
                    d2 /= d3;

                    double currentX = x;
                    double currentY = y;
                    double currentZ = z;
                    double dist = 0D;
                    for (float stepSize = 0.3F; dist <= size; ) {
                        double deltaX = currentX - x;
                        double deltaY = currentY - y;
                        double deltaZ = currentZ - z;
                        dist = Math.sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);
                        BlockPos pos = new BlockPos(Mth.floor(currentX), Mth.floor(currentY), Mth.floor(currentZ));
                        if (!level.isInWorldBounds(pos)) break;
                        BlockState state = level.getBlockState(pos);
                        if (!state.isAir()) {
                            float resistance = state.getExplosionResistance(level, pos, explosion.compat);
                            if (maximum < resistance) break;
                        }
                        affectedBlocks.add(pos.immutable());
                        currentX += d0 * stepSize;
                        currentY += d1 * stepSize;
                        currentZ += d2 * stepSize;
                    }
                }
            }
        }
        return affectedBlocks;
    }
}
