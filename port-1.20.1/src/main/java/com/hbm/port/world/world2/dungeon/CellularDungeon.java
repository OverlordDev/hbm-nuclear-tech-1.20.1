package com.hbm.port.world.world2.dungeon;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.world.generator.CellularDungeon}: the recursive room composer and
 * generator. All fields keep the original names and semantics, including the shared mutable
 * {@code cells}/{@code doors}/{@code order} buffers of the singleton dungeon instance (the
 * original queues every room write in {@link TimedGenerator}, so the circle job of an earlier
 * floor reads the cell array of the last composed floor, exactly as the original did).
 */
public class CellularDungeon {
    CellularDungeonRoom[][] cells;
    DungeonDirection[][] doors;
    final List<int[]> order = new ArrayList<>();

    final int dimX;
    final int dimZ;
    public int width;
    public int height;
    public final List<BlockState> floor = new ArrayList<>();
    public final List<BlockState> ceiling = new ArrayList<>();
    public final List<BlockState> wall = new ArrayList<>();
    public final List<CellularDungeonRoom> rooms = new ArrayList<>();
    final int tries;
    final int branches;
    boolean isGenerating;
    int rec;

    public CellularDungeon(int width, int height, int dimX, int dimZ, int tries, int branches) {
        this.dimX = dimX;
        this.dimZ = dimZ;
        this.width = width;
        this.height = height;
        this.tries = tries;
        this.branches = branches;
    }

    public CellularDungeon(int width, int height, int dimX, int dimZ, int tries, int branches,
                           BlockState floor, BlockState ceiling, BlockState wall) {
        this(width, height, dimX, dimZ, tries, branches);
        this.floor.add(floor);
        this.ceiling.add(ceiling);
        this.wall.add(wall);
    }

    public void generate(Level world, int x, int y, int z, RandomSource rand) {
        if (isGenerating) return;
        isGenerating = true;

        x -= dimX * width / 2;
        z -= dimZ * width / 2;

        compose(rand);

        for (int[] coord : order) {
            if (coord == null || coord.length != 2) continue;
            int dx = coord[0];
            int dz = coord[1];
            if (cells[dx][dz] != null) {
                if (doors[dx][dz] == null) doors[dx][dz] = DungeonDirection.UNKNOWN;
                cells[dx][dz].generate(world, x + dx * (width - 1), y, z + dz * (width - 1), doors[dx][dz]);
            }
        }

        isGenerating = false;
    }

    public void compose(RandomSource rand) {
        cells = new CellularDungeonRoom[dimX][dimZ];
        doors = new DungeonDirection[dimX][dimZ];
        order.clear();

        int startX = dimX / 2;
        int startZ = dimZ / 2;

        cells[startX][startZ] = DungeonToolbox.getRandom(rooms, rand);
        doors[startX][startZ] = DungeonDirection.UNKNOWN;
        order.add(new int[]{startX, startZ});

        rec = 0;
        addRoom(startX, startZ, rand, DungeonDirection.UNKNOWN, DungeonToolbox.getRandom(rooms, rand));
    }

    /** If x and z are occupied, this recurses to the next nearby random space. */
    private boolean addRoom(int x, int z, RandomSource rand, DungeonDirection door, CellularDungeonRoom room) {
        rec++;
        if (rec > tries) return false;

        if (x < 0 || z < 0 || x >= dimX || z >= dimZ) return false;

        if (cells[x][z] != null) {
            DungeonDirection dir = DungeonDirection.random(rand);
            addRoom(x + dir.offsetX, z + dir.offsetZ, rand, dir.opposite(),
                    DungeonToolbox.getRandom(rooms, rand));
            return false;
        }

        if (room.daisyChain == null || addRoom(x + room.daisyDirection.offsetX, z + room.daisyDirection.offsetZ,
                rand, DungeonDirection.UNKNOWN, room.daisyChain)) {
            cells[x][z] = room;
            doors[x][z] = door;
            order.add(new int[]{x, z});
        }

        for (int i = 0; i < branches; i++) {
            DungeonDirection dir = DungeonDirection.random(rand);
            addRoom(x + dir.offsetX, z + dir.offsetZ, rand, dir.opposite(),
                    DungeonToolbox.getRandom(rooms, rand));
        }

        return true;
    }

    public CellularDungeonRoom cell(int x, int z) {
        return cells == null || x < 0 || z < 0 || x >= cells.length || z >= cells[x].length ? null : cells[x][z];
    }

    public DungeonDirection door(int x, int z) {
        return doors == null || x < 0 || z < 0 || x >= doors.length || z >= doors[x].length ? null : doors[x][z];
    }

    public int dimX() { return this.dimX; }
    public int dimZ() { return this.dimZ; }
    public int tries() { return this.tries; }
    public int branches() { return this.branches; }
    public List<int[]> order() { return this.order; }
}
