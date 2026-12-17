package com.hbm.port.material.coltan;

import com.hbm.port.config.HbmConfig;
import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest;

/**
 * The coltan deposit of {@code HbmWorldGen}: one place per world, {@code Random(seed + 5).nextGaussian() * 1500} on both
 * axes, around which every chunk tries two times five veins. Attempt {@code r} only counts when the vein lies within
 * {@code 750 / r} blocks of the centre, so the ore is thick in the middle and thins out towards the rim. Veins are
 * four blocks of ore in stone at y 15 to 39. The coltan compass points at the centre computed here.
 */
public class ColtanDeposit extends Feature<NoneFeatureConfiguration> {
    public static final int RANGE = 750;
    private static final RuleTest STONE = new BlockMatchTest(Blocks.STONE);

    public ColtanDeposit(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    /** {@code colRand = new Random(seed + 5)}: the first gaussian is x, the second is z. */
    public static int[] center(long seed) {
        Random random = new Random(seed + 5);
        int x = (int) (random.nextGaussian() * 1500);
        int z = (int) (random.nextGaussian() * 1500);
        return new int[] {x, z};
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (!HbmConfig.X528_ENABLE_COLTAN_DEPOSIT.get()) return false;
        int[] center = center(context.level().getSeed());
        return generate(context.level(), context.random(), context.origin().getX() & ~15, context.origin().getZ() & ~15,
                center[0], center[1]);
    }

    /** The per-chunk body: two rounds of attempts {@code r = 1..5} with a range of {@code 750 / r}. */
    public static boolean generate(WorldGenLevel level, RandomSource random, int chunkX, int chunkZ, int colX, int colZ) {
        boolean placed = false;
        Block ore = ColtanRegistration.block("ore_coltan");
        OreConfiguration config = new OreConfiguration(List.of(OreConfiguration.target(STONE, ore.defaultBlockState())), 4);
        for (int k = 0; k < 2; k++) {
            for (int r = 1; r <= 5; r++) {
                int x = chunkX + random.nextInt(16);
                int y = random.nextInt(25) + 15;
                int z = chunkZ + random.nextInt(16);
                int range = RANGE / r;
                if (x <= colX + range && x >= colX - range && z <= colZ + range && z >= colZ - range) {
                    placed |= Feature.ORE.place(config, level, null, random, new BlockPos(x, y, z));
                }
            }
        }
        return placed;
    }
}
