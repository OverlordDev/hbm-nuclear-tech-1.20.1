package com.hbm.port.world.world2.wiaj;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Headless port of {@code com.hbm.wiaj.WorldInAJar}: the small in-memory block grid the WIAJ
 * canning scenes animate. The original stored 1.7.10 Block + metadata + TileEntity arrays; the
 * port stores vanilla {@link BlockState}s and opaque tile markers (duct/pipe descriptors or
 * {@code Dummies.JarDummyConnector}). Out-of-bounds reads return air and writes are ignored,
 * exactly like the original. The client renderer ({@code GuiWorldInAJar}) is not ported.
 */
public final class WorldInAJar {
    public final int sizeX;
    public final int sizeY;
    public final int sizeZ;
    public int lightlevel = 15;

    private BlockState[][][] blocks;
    private Object[][][] tiles;

    public WorldInAJar(int x, int y, int z) {
        this.sizeX = x;
        this.sizeY = y;
        this.sizeZ = z;
        this.blocks = new BlockState[x][y][z];
        this.tiles = new Object[x][y][z];
    }

    public void nuke() {
        this.blocks = new BlockState[sizeX][sizeY][sizeZ];
        this.tiles = new Object[sizeX][sizeY][sizeZ];
    }

    public BlockState getBlock(int x, int y, int z) {
        if (x < 0 || x >= sizeX || y < 0 || y >= sizeY || z < 0 || z >= sizeZ) {
            return Blocks.AIR.defaultBlockState();
        }
        BlockState state = this.blocks[x][y][z];
        return state != null ? state : Blocks.AIR.defaultBlockState();
    }

    public void setBlock(int x, int y, int z, BlockState state) {
        if (x < 0 || x >= sizeX || y < 0 || y >= sizeY || z < 0 || z >= sizeZ) return;
        this.blocks[x][y][z] = state;
    }

    public Object getTile(int x, int y, int z) {
        if (x < 0 || x >= sizeX || y < 0 || y >= sizeY || z < 0 || z >= sizeZ) return null;
        return this.tiles[x][y][z];
    }

    public void setTile(int x, int y, int z, Object tile) {
        if (x < 0 || x >= sizeX || y < 0 || y >= sizeY || z < 0 || z >= sizeZ) return;
        this.tiles[x][y][z] = tile;
    }

    public boolean isAirBlock(int x, int y, int z) {
        return getBlock(x, y, z).isAir();
    }

    public BlockPos pos(int x, int y, int z) {
        return new BlockPos(x, y, z);
    }
}
