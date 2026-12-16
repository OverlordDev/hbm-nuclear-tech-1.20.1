package com.hbm.port.world.world2.dungeon;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of the box-building and random-selection half of {@code com.hbm.world.generator.DungeonToolbox}.
 * The world-writing methods use {@code level.setBlock(pos, state, 2)} exactly like the original
 * {@code world.setBlock(i, j, k, block, meta, 2)} and take their random from the level's
 * {@code world.rand}. The original ore/flower helpers are unused by the cellular dungeon and live
 * in the port's feature classes instead.
 */
public final class DungeonToolbox {
    private DungeonToolbox() { }

    public static void generateBox(Level world, int x, int y, int z, int sx, int sy, int sz,
                                   List<BlockState> blocks) {
        if (blocks.isEmpty()) return;
        for (int i = x; i < x + sx; i++) {
            for (int j = y; j < y + sy; j++) {
                for (int k = z; k < z + sz; k++) {
                    BlockState state = getRandom(blocks, world.getRandom());
                    world.setBlock(new BlockPos(i, j, k), state, 2);
                }
            }
        }
    }

    public static void generateBox(Level world, int x, int y, int z, int sx, int sy, int sz,
                                   BlockState state) {
        for (int i = x; i < x + sx; i++) {
            for (int j = y; j < y + sy; j++) {
                for (int k = z; k < z + sz; k++) {
                    world.setBlock(new BlockPos(i, j, k), state, 2);
                }
            }
        }
    }

    public static <T> T getRandom(List<T> list, RandomSource rand) {
        if (list.isEmpty()) return null;
        return list.get(rand.nextInt(list.size()));
    }
}
