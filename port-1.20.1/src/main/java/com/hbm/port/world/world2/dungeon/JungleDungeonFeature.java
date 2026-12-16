package com.hbm.port.world.world2.dungeon;

import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.config.HbmConfig;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Port of the jungle-dungeon branch of {@code HbmWorldGen.generateSurface}:
 * {@code WorldConfig.jungleStructure > 0 && rand.nextInt(WorldConfig.jungleStructure) == 0}
 * inside the jungle biomes, the three stacked {@link JungleDungeon} floors at y 20, 24 and 28,
 * and the surface marker column (three {@code deco_titanium} blocks and one
 * {@code redstone_block}) at the original surface height.
 *
 * <p>The three dungeon calls share the {@link CellularDungeonFactory#jungle()} singleton and
 * use the level's global random, exactly like the original {@code world.rand}. The placed
 * feature therefore carries only {@code in_square} and {@code biome}; the chunk roll lives in
 * {@link #shouldGenerate(RandomSource)} and reads the new {@code 4.23_jungleDungeonSpawn}
 * config option (default 2000).</p>
 */
public class JungleDungeonFeature extends Feature<NoneFeatureConfiguration> {
    public static final int FLOOR_Y_BOTTOM = 20;
    public static final int FLOOR_Y_MIDDLE = 24;
    public static final int FLOOR_Y_TOP = 28;
    public static final int MARKER_TITANIUM = 3;

    public JungleDungeonFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (!shouldGenerate(context.random())) return false;
        BlockPos origin = context.origin();
        ServerLevel server = context.level() instanceof net.minecraft.server.level.WorldGenRegion region
                ? region.getLevel() : null;
        if (server == null) return false;
        generateDungeon(server, origin.getX(), origin.getZ(), server.getRandom());
        placeMarker(context.level(), origin.getX(), origin.getZ());
        return true;
    }

    /** {@code WorldConfig.jungleStructure > 0 && rand.nextInt(jungleStructure) == 0}. */
    public static boolean shouldGenerate(RandomSource random) {
        int spawn = HbmConfig.jungleDungeonSpawn();
        return spawn > 0 && random.nextInt(spawn) == 0;
    }

    /** Queues the three original dungeon floors through {@link TimedGenerator}. */
    public static void generateDungeon(ServerLevel level, int x, int z, RandomSource rand) {
        CellularDungeonFactory.jungle().generate(level, x, FLOOR_Y_BOTTOM, z, rand);
        CellularDungeonFactory.jungle().generate(level, x, FLOOR_Y_MIDDLE, z, rand);
        CellularDungeonFactory.jungle().generate(level, x, FLOOR_Y_TOP, z, rand);
    }

    /** The original surface marker: three deco_titanium and one redstone_block above them. */
    public static void placeMarker(net.minecraft.world.level.LevelAccessor level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        for (int f = 0; f < MARKER_TITANIUM; f++) {
            level.setBlock(new BlockPos(x, y + f, z), DecoRegistration.DECO_TITANIUM.get().defaultBlockState(), 3);
        }
        level.setBlock(new BlockPos(x, y + MARKER_TITANIUM, z), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
    }

    /** Convenience for tests and callers that already own a server level. */
    public static void generateAt(ServerLevel level, int x, int z, RandomSource rand) {
        generateDungeon(level, x, z, rand);
        placeMarker(level, x, z);
    }
}
