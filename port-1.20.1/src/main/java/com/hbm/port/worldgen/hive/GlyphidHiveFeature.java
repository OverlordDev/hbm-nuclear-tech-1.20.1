package com.hbm.port.worldgen.hive;

import com.hbm.port.block.glyphid.GlyphidHive;
import com.hbm.port.config.HbmConfig;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Port of the worldgen half of {@code com.hbm.world.feature.GlyphidHive}, the branch of
 * {@code HbmWorldGen.generateSurface} that runs inside the dungeon gate on the overworld.
 *
 * <p>The original rolled {@code rand.nextInt(10) == 0} for an infested hive, read the surface
 * height at the chosen column, then walked {@code k} from 3 down to -1 looking for a normal cube
 * at {@code y - 1 + k} and built the hive at {@code y + k}. The same body is kept here: the placed
 * feature's heightmap modifier supplies the surface {@code y}, and {@link #placeHive} performs the
 * same three-above/one-below ground search before delegating the 11 x 11 x 5 layout to the ported
 * {@link GlyphidHive#generateSmall}. Its block substitutions (three base/spawner ids instead of
 * subtype metadata, no {@code deco_loot}) are the ones the glyphid slice already documents, so the
 * hive worldgen and the scout-built hive stay one implementation.</p>
 *
 * <p>The chunk roll is the original {@code HbmWorldGen} one, now config-driven: {@code place}
 * first asks {@link #shouldGenerate} ({@code MobConfig.enableHives} and
 * {@code rand.nextInt(MobConfig.hiveSpawn) == 0}, both from {@code HbmConfig}). The placed
 * feature therefore carries no {@code rarity_filter} anymore; at the default
 * {@code hiveSpawn = 256} the odds are exactly the former 1-in-256 filter. {@code placeHive}
 * itself stays ungated (it is the direct port of the generation body and the scout/test entry
 * point), matching the original where the config gate sat in the worldgen caller.</p>
 */
public class GlyphidHiveFeature extends Feature<NoneFeatureConfiguration> {
    /** {@code MobConfig.hiveSpawn} original default: the average amount of chunks per hive. */
    public static final int RARITY_CHUNKS = 256;
    /** {@code rand.nextInt(10) == 0}: one hive in ten uses the infested block set. */
    public static final int INFECTED_ONE_IN = 10;
    /** {@code for(int k = 3; k >= -1; k--)}: how far above the surface the ground search starts. */
    public static final int GROUND_SEARCH_ABOVE = 3;
    /** The {@code k >= -1} bound: how far below the surface the ground search reaches. */
    public static final int GROUND_SEARCH_BELOW = 1;

    public GlyphidHiveFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return shouldGenerate(context.random())
                && placeHive(context.level(), context.origin(), context.random());
    }

    /**
     * The original worldgen gate: hives enabled ({@code 12.G00_enableHives}) and the
     * 1-in-{@code hiveSpawn} chunk roll ({@code 12.G01_hiveSpawn}).
     */
    public static boolean shouldGenerate(RandomSource random) {
        return HbmConfig.enableHives() && random.nextInt(HbmConfig.hiveSpawn()) == 0;
    }

    /**
     * The original {@code HbmWorldGen} body. Returns true when a ground block was found and the
     * hive was built, false when the column had no normal cube in the searched range.
     */
    public static boolean placeHive(WorldGenLevel level, BlockPos surface, RandomSource random) {
        boolean infected = random.nextInt(INFECTED_ONE_IN) == 0;

        for (int k = GROUND_SEARCH_ABOVE; k >= -GROUND_SEARCH_BELOW; k--) {
            BlockPos ground = surface.offset(0, k - 1, 0);
            if (!level.getBlockState(ground).isSolidRender(level, ground)) continue;

            GlyphidHive.generateSmall(level, surface.getX(), surface.getY() + k, surface.getZ(),
                    random, infected, true);
            return true;
        }
        return false;
    }
}
