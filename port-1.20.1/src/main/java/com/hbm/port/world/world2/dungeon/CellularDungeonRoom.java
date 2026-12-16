package com.hbm.port.world.world2.dungeon;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.world.generator.CellularDungeonRoom}. The base room generates its
 * floor, air volume, ceiling and the four walls immediately with 1x2 door openings. The jungle
 * rooms override both methods to enqueue the same writes through {@link TimedGenerator}.
 */
public class CellularDungeonRoom {
    protected CellularDungeon parent;
    protected CellularDungeonRoom daisyChain = null;
    protected DungeonDirection daisyDirection = DungeonDirection.UNKNOWN;

    public CellularDungeonRoom(CellularDungeon parent) {
        this.parent = parent;
    }

    /** Per generation only one door is made; multiple doors come from daisy chaining. */
    public void generate(Level world, int x, int y, int z, DungeonDirection door) {
        generateMain(world, x, y, z);
        for (int i = 0; i < 4; i++) {
            DungeonDirection dir = DungeonDirection.values()[i];
            generateWall(world, x, y, z, dir, dir == door);
        }
    }

    public void generateMain(Level world, int x, int y, int z) {
        DungeonToolbox.generateBox(world, x, y, z, parent.width, 1, parent.width, parent.floor);
        DungeonToolbox.generateBox(world, x, y + 1, z, parent.width, parent.height - 1, parent.width,
                Blocks.AIR.defaultBlockState());
        DungeonToolbox.generateBox(world, x, y + parent.height - 1, z, parent.width, 1, parent.width, parent.ceiling);
    }

    public void generateWall(Level world, int x, int y, int z, DungeonDirection wall, boolean door) {
        if (wall == DungeonDirection.NORTH) {
            DungeonToolbox.generateBox(world, x, y + 1, z, parent.width, parent.height - 2, 1, parent.wall);
            if (door) {
                DungeonToolbox.generateBox(world, x + parent.width / 2, y + 1, z, 1, 2, 1,
                        Blocks.AIR.defaultBlockState());
            }
        }
        if (wall == DungeonDirection.SOUTH) {
            DungeonToolbox.generateBox(world, x, y + 1, z + parent.width - 1, parent.width, parent.height - 2, 1,
                    parent.wall);
            if (door) {
                DungeonToolbox.generateBox(world, x + parent.width / 2, y + 1, z + parent.width - 1, 1, 2, 1,
                        Blocks.AIR.defaultBlockState());
            }
        }
        if (wall == DungeonDirection.WEST) {
            DungeonToolbox.generateBox(world, x, y + 1, z, 1, parent.height - 2, parent.width, parent.wall);
            if (door) {
                DungeonToolbox.generateBox(world, x, y + 1, z + parent.width / 2, 1, 2, 1,
                        Blocks.AIR.defaultBlockState());
            }
        }
        if (wall == DungeonDirection.EAST) {
            DungeonToolbox.generateBox(world, x + parent.width - 1, y + 1, z, 1, parent.height - 2, parent.width,
                    parent.wall);
            if (door) {
                DungeonToolbox.generateBox(world, x + parent.width - 1, y + 1, z + parent.width / 2, 1, 2, 1,
                        Blocks.AIR.defaultBlockState());
            }
        }
    }

    protected static BlockState air() {
        return Blocks.AIR.defaultBlockState();
    }
}
