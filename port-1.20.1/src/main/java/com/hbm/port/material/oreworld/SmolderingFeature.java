package com.hbm.port.material.oreworld;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Port of the {@code ore_nether_smoldering} part of {@code HbmWorldGen.generateNether}:
 * 30 independent attempts per chunk, each picking {@code x = chunkX*16 + rand.nextInt(16)},
 * {@code z = chunkZ*16 + rand.nextInt(16)} and {@code d = 16 + rand.nextInt(96)}, then scanning
 * {@code y = d - 5 .. d} and turning netherrack with air above into
 * {@code ore_nether_smoldering}. The placed feature runs once per nether chunk; the per-chunk
 * RNG is the 1.20 feature random (seed differs from the 1.7.10 chunk RNG; structure documented
 * in {@code merge/oreworld1/NOTES.md}).
 */
public class SmolderingFeature extends Feature<NoneFeatureConfiguration> {
    public static final int COLUMNS = 30;
    public static final int MIN_START = 16;
    public static final int START_VARIANCE = 96;
    public static final int DEPTH = 5;

    public SmolderingFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        BlockPos origin = context.origin();
        int baseX = (origin.getX() >> 4) << 4;
        int baseZ = (origin.getZ() >> 4) << 4;
        return generate(context.level(), baseX, baseZ, context.random());
    }

    /** The original loop; {@code chunkMinX/chunkMinZ} are the target chunk's minimum block coords. */
    public static boolean generate(WorldGenLevel level, int chunkMinX, int chunkMinZ, RandomSource random) {
        int placed = 0;
        for (int k = 0; k < COLUMNS; k++) {
            int x = chunkMinX + random.nextInt(16);
            int z = chunkMinZ + random.nextInt(16);
            int d = MIN_START + random.nextInt(START_VARIANCE);
            for (int y = d - DEPTH; y <= d; y++) {
                BlockPos pos = new BlockPos(x, y, z);
                if (level.getBlockState(pos.above()).isAir() && level.getBlockState(pos).is(Blocks.NETHERRACK)) {
                    level.setBlock(pos, OreWorldRegistration.ORE_NETHER_SMOLDERING.get().defaultBlockState(), 2);
                    placed++;
                }
            }
        }
        return placed > 0;
    }
}
