package com.hbm.port.item.deton;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.blocks.bomb.IDetConnectible}: a block that detonating cord can visually
 * connect to. The original renderer drew cord arms toward neighbouring connectible blocks; the
 * port keeps the query (both det blocks implement it) but renders static cubes, so the arms are
 * not drawn.
 */
public interface IDetConnectible {
    /** {@code canConnectToDetCord}: always true in the original. */
    default boolean canConnectToDetCord(LevelReader level, BlockPos pos, Direction dir) {
        return true;
    }

    /** {@code IDetConnectible.isConnectible}. */
    static boolean isConnectible(LevelReader level, BlockPos pos, Direction dir) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof IDetConnectible connectible
                && connectible.canConnectToDetCord(level, pos, dir);
    }
}
