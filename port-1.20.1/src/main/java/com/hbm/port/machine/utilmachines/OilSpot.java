package com.hbm.port.machine.utilmachines;

import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.machine.oil.OilRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Port of {@code com.hbm.world.feature.OilSpot.generateOilSpot}: the fracking tower's environmental
 * damage. Every drained deposit calls it with the original {@code width = 75}, {@code count = 10}
 * and {@code addWillows = false}, so up to ten random surface spots within one sigma of 75 blocks
 * are turned into oily dirt, dead dirt, dirty sand or cracked stone, and the plants on them die.
 *
 * <p>The original replaces plants with {@code ModBlocks.plant_dead} subtypes; that block is not
 * ported, so plants are removed instead of replaced (documented deviation). The mustard-willow
 * exceptions need the unported {@code plant_flower}/{@code plant_tall} and are therefore omitted.
 * {@code World.getHeightValue} maps to the 1.20.1 {@code MOTION_BLOCKING} heightmap.</p>
 */
public final class OilSpot {
    private OilSpot() { }

    public static void generateOilSpot(Level level, int x, int z, int width, int count, boolean addWillows) {
        for (int i = 0; i < count; i++) {
            int rX = x + (int) (level.random.nextGaussian() * width);
            int rZ = z + (int) (level.random.nextGaussian() * width);
            // 1.20 loads chunks on demand; the original could rely on the loaded 1.7.10 area. Spots
            // whose chunk is not loaded are skipped instead of generating a chunk during a drill.
            if (!level.hasChunkAt(new BlockPos(rX, level.getMinBuildHeight(), rZ))) continue;
            int rY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, rX, rZ);

            for (int y = rY; y > rY - 4; y--) {
                BlockPos pos = new BlockPos(rX, y, rZ);
                if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)) continue;

                BlockPos belowPos = pos.below();
                BlockState ground = level.getBlockState(pos);
                BlockState below = level.getBlockState(belowPos);

                if (below.isSolidRender(level, belowPos) && !ground.is(DecoRegistration.DIRT_DEAD.get())) {
                    if (ground.is(Blocks.GRASS) || ground.is(Blocks.TALL_GRASS) || ground.is(Blocks.FERN)
                            || ground.is(Blocks.LARGE_FERN) || ground.getBlock() instanceof BushBlock) {
                        // plant_dead is not ported: the plant is removed instead of replaced.
                        level.removeBlock(pos, false);
                    }
                }

                if (ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.DIRT)) {
                    level.setBlock(pos, (level.random.nextInt(10) == 0
                            ? DecoRegistration.DIRT_OILY.get() : DecoRegistration.DIRT_DEAD.get()).defaultBlockState(), 3);
                    break;
                } else if (ground.is(Blocks.SAND) || ground.is(OilRegistration.ORE_OIL_SAND.get())) {
                    level.setBlock(pos, DecoRegistration.SAND_DIRTY.get().defaultBlockState(), 3);
                    break;
                } else if (ground.is(Blocks.RED_SAND)) {
                    level.setBlock(pos, DecoRegistration.SAND_DIRTY_RED.get().defaultBlockState(), 3);
                    break;
                } else if (ground.is(Blocks.STONE)) {
                    level.setBlock(pos, DecoRegistration.STONE_CRACKED.get().defaultBlockState(), 3);
                    break;
                } else if (ground.is(BlockTags.LEAVES)) {
                    level.removeBlock(pos, false);
                    break;
                }
            }
        }
    }
}
