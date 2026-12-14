package com.hbm.port.block.depth;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/**
 * Port of {@code com.hbm.world.feature.DepthDeposit.generate}: a sphere of {@code size} radius in
 * which cells with {@code len + rand.nextInt(2) < size * fill} become the ore and the rest of the
 * sphere becomes the filler stratum. Only the generated rock ({@code stone} overworld,
 * {@code netherrack} nether) and {@code bedrock} are replaced, and {@code y} outside 1..126 is
 * skipped, exactly as the original {@code isReplaceableOreGen(..., genTarget/bedrock)} check and
 * its {@code j < 1 || j > 126} guard.
 */
public class DepthDepositFeature extends Feature<DepthDepositConfig> {
    public DepthDepositFeature(Codec<DepthDepositConfig> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<DepthDepositConfig> context) {
        return generate(context.level(), context.origin(), context.config(), context.random());
    }

    /** The original sphere body. Returns true when at least one cell was replaced. */
    public static boolean generate(WorldGenLevel level, BlockPos origin, DepthDepositConfig config, RandomSource random) {
        boolean placed = false;
        int size = config.size();
        for (int dx = -size; dx <= size; dx++) {
            for (int dy = -size; dy <= size; dy++) {
                for (int dz = -size; dz <= size; dz++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (pos.getY() < 1 || pos.getY() > 126) continue;
                    double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    Block current = level.getBlockState(pos).getBlock();
                    if (current != config.target() && current != Blocks.BEDROCK) continue;
                    if (len + random.nextInt(2) < size * config.fill()) {
                        level.setBlock(pos, config.ore().defaultBlockState(), 2);
                        placed = true;
                    } else if (len + random.nextInt(2) <= size) {
                        level.setBlock(pos, config.filler().defaultBlockState(), 2);
                        placed = true;
                    }
                }
            }
        }
        return placed;
    }
}
