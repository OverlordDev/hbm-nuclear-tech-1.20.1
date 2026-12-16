package com.hbm.port.explosion;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** {@code BlockAllocatorWater}: like the standard allocator, but liquids neither eat power nor are affected. */
public class BlockAllocatorWater implements IBlockAllocator {
    protected int resolution;

    public BlockAllocatorWater(int resolution) {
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

                    float powerRemaining = size * (0.7F + level.random.nextFloat() * 0.6F);
                    double currentX = x;
                    double currentY = y;
                    double currentZ = z;
                    for (float stepSize = 0.3F; powerRemaining > 0F; powerRemaining -= stepSize * 0.75F) {
                        BlockPos pos = new BlockPos(Mth.floor(currentX), Mth.floor(currentY), Mth.floor(currentZ));
                        if (!level.isInWorldBounds(pos)) break;
                        BlockState state = level.getBlockState(pos);
                        boolean liquid = !state.getFluidState().isEmpty();
                        if (!state.isAir() && !liquid) {
                            float resistance = state.getExplosionResistance(level, pos, explosion.compat);
                            powerRemaining -= (resistance + 0.3F) * stepSize;
                        }
                        if (powerRemaining > 0F && !liquid) affectedBlocks.add(pos.immutable());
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
