package com.hbm.port.world.world2.plants;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/**
 * Port of {@code DungeonToolbox.generateFlowers} using 1.7.10 {@code WorldGenFlowers}:
 * the placed feature modifiers pick the original {@code chunkX*16 + rand.nextInt(16) + 8}
 * column and the {@code WORLD_SURFACE_WG} height, then this feature runs the original 64
 * attempts at {@code x + rand(8) - rand(8)}, {@code y + rand(4) - rand(4)},
 * {@code z + rand(8) - rand(8)}, placing the configured plant only when the target is air,
 * the block below is grass, and the plant's {@code canSurvive} check passes.
 *
 * <p>This preserves the original quirk that reeds ({@code plant_reeds}) require water below
 * but the 1.7.10 flower generator requires grass below, so the reeds features never place a
 * block (identical to the 1.7.10 behaviour of calling {@code WorldGenFlowers} with reeds).</p>
 */
public class LegacyFlowerFeature extends Feature<LegacyFlowerConfiguration> {
    public static final int ATTEMPTS = 64;

    public LegacyFlowerFeature(Codec<LegacyFlowerConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<LegacyFlowerConfiguration> context) {
        BlockPos origin = context.origin();
        return placePlant(context.level(), origin.getX(), origin.getY(), origin.getZ(),
                context.config().state().defaultBlockState(), context.random());
    }

    /** The 1.7.10 {@code WorldGenFlowers.generate} loop. */
    public static boolean placePlant(LevelAccessor world, int x, int y, int z, BlockState plant, RandomSource rand) {
        for (int i = 0; i < ATTEMPTS; i++) {
            int px = x + rand.nextInt(8) - rand.nextInt(8);
            int py = y + rand.nextInt(4) - rand.nextInt(4);
            int pz = z + rand.nextInt(8) - rand.nextInt(8);
            BlockPos pos = new BlockPos(px, py, pz);
            if (world.getBlockState(pos).is(Blocks.AIR)
                    && world.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK)
                    && plant.canSurvive(world, pos)
                    && plant.getBlock().canSurvive(plant, world, pos)) {
                world.setBlock(pos, plant, 2);
            }
        }
        return true;
    }
}
