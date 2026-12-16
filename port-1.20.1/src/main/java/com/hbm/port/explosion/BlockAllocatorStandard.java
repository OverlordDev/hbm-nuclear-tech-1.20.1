package com.hbm.port.explosion;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * {@code BlockAllocatorStandard}: shell rays at 0.3 steps, each ray starts at
 * {@code size * (0.7 + rand * 0.6)}, every step costs {@code 0.3 * 0.75} power and a solid block
 * costs an extra {@code (resistance + 0.3) * 0.3}. The Forge can-affect check of the original has
 * no 1.20.1 equivalent here and is skipped.
 */
public class BlockAllocatorStandard implements IBlockAllocator {
    protected int resolution;

    public BlockAllocatorStandard() {
        this(16);
    }

    public BlockAllocatorStandard(int resolution) {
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
                        if (!state.isAir()) {
                            float resistance = state.getExplosionResistance(level, pos, explosion.compat);
                            powerRemaining -= (resistance + 0.3F) * stepSize;
                        }
                        if (powerRemaining > 0F) affectedBlocks.add(pos.immutable());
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
