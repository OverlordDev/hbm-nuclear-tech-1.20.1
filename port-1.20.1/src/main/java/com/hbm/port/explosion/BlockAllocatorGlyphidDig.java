package com.hbm.port.explosion;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * {@code BlockAllocatorGlyphidDig}: the bulkie allocator plus the original hard stop at a glyphid
 * spawner block. In 1.20.1 the spawner exists as {@code glyphid_spawner},
 * {@code glyphid_spawner_infested} and {@code glyphid_spawner_rad}.
 */
public class BlockAllocatorGlyphidDig implements IBlockAllocator {
    protected double maximum;
    protected int resolution;

    public BlockAllocatorGlyphidDig(double maximum) {
        this(maximum, 16);
    }

    public BlockAllocatorGlyphidDig(double maximum, int resolution) {
        this.maximum = maximum;
        this.resolution = resolution;
    }

    static boolean isGlyphidSpawner(BlockState state) {
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return id.equals("glyphid_spawner") || id.equals("glyphid_spawner_infested")
                || id.equals("glyphid_spawner_rad");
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
                            if (maximum < resistance || isGlyphidSpawner(state)) break;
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
