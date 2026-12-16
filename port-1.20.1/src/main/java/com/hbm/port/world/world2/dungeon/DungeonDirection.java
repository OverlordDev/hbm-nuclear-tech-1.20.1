package com.hbm.port.world.world2.dungeon;

import net.minecraft.util.RandomSource;

/**
 * The four horizontal ForgeDirection orientations used by the original cellular dungeon,
 * in the original {@code ForgeDirection.getOrientation(2..5)} order: NORTH, SOUTH, WEST, EAST.
 * {@link #UNKNOWN} is the original {@code ForgeDirection.UNKNOWN} (no door).
 */
public enum DungeonDirection {
    NORTH(0, -1), SOUTH(0, 1), WEST(-1, 0), EAST(1, 0), UNKNOWN(0, 0);

    public final int offsetX;
    public final int offsetZ;

    DungeonDirection(int offsetX, int offsetZ) {
        this.offsetX = offsetX;
        this.offsetZ = offsetZ;
    }

    public DungeonDirection opposite() {
        return switch (this) {
            case NORTH -> SOUTH;
            case SOUTH -> NORTH;
            case WEST -> EAST;
            case EAST -> WEST;
            default -> UNKNOWN;
        };
    }

    /** {@code CellularDungeon.getRandomDir}: {@code ForgeDirection.getOrientation(rand.nextInt(4) + 2)}. */
    public static DungeonDirection random(RandomSource rand) {
        return values()[rand.nextInt(4)];
    }
}
