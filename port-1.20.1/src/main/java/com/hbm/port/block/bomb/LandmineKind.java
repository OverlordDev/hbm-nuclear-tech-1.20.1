package com.hbm.port.block.bomb;

import com.hbm.port.weapon.Guns8Impacts;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * The five {@code com.hbm.blocks.bomb.Landmine} instances with their original trigger boxes and
 * blast settings (server config defaults).
 *
 * <table>
 *   <tr><th>block</th><th>range</th><th>height</th><th>radius</th><th>damage</th><th>blocks</th></tr>
 *   <tr><td>mine_ap</td><td>1.5</td><td>1</td><td>3</td><td>10</td><td>none</td></tr>
 *   <tr><td>mine_he</td><td>2</td><td>5</td><td>4</td><td>35</td><td>16 rays, 1/size drops</td></tr>
 *   <tr><td>mine_shrap</td><td>1.5</td><td>1</td><td>3</td><td>7.5</td><td>none</td></tr>
 *   <tr><td>mine_naval</td><td>2.5</td><td>1</td><td>25</td><td>60</td><td>32 rays, water allocator</td></tr>
 *   <tr><td>mine_fat</td><td>2.5</td><td>1</td><td>10</td><td>100 x1.5 range</td><td>64 rays, 1/10 drops</td></tr>
 * </table>
 */
public enum LandmineKind {
    AP("mine_ap", 1.5D, 1D, 5, 0, 5, 11, 1, 11,
            3F, 10F, 0.5D, 1F, BombExplosion.Allocator.STANDARD, 0, BombExplosion.DropMode.NONE, 0D),
    HE("mine_he", 2D, 5D, 4, 0, 4, 12, 2, 12,
            4F, 35F, 1D, 1F, BombExplosion.Allocator.STANDARD, 16, BombExplosion.DropMode.NORMAL, 0D),
    SHRAP("mine_shrap", 1.5D, 1D, 5, 0, 5, 11, 1, 11,
            3F, 7.5F, 0.5D, 1F, BombExplosion.Allocator.STANDARD, 0, BombExplosion.DropMode.NONE, 0D),
    NAVAL("mine_naval", 2.5D, 1D, 0, 0, 0, 16, 16, 16,
            25F, 60F, 0.5D, 1F, BombExplosion.Allocator.WATER, 32, BombExplosion.DropMode.NORMAL, 5D),
    FAT("mine_fat", 2.5D, 1D, 5, 0, 4, 11, 6, 12,
            10F, 100F, 2D, 1.5F, BombExplosion.Allocator.STANDARD, 64, BombExplosion.DropMode.NORMAL, 0D);

    private final String id;
    private final double range;
    private final double height;
    private final int minX;
    private final int minY;
    private final int minZ;
    private final int maxX;
    private final int maxY;
    private final int maxZ;
    private final float radius;
    private final float damage;
    private final double nodeDist;
    private final float rangeMod;
    private final BombExplosion.Allocator allocator;
    private final int resolution;
    private final BombExplosion.DropMode drops;
    private final double offset;

    LandmineKind(String id, double range, double height, int minX, int minY, int minZ, int maxX,
            int maxY, int maxZ, float radius, float damage, double nodeDist, float rangeMod,
            BombExplosion.Allocator allocator, int resolution, BombExplosion.DropMode drops,
            double offset) {
        this.id = id;
        this.range = range;
        this.height = height;
        this.minX = minX;
        this.minY = minY;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxY = maxY;
        this.maxZ = maxZ;
        this.radius = radius;
        this.damage = damage;
        this.nodeDist = nodeDist;
        this.rangeMod = rangeMod;
        this.allocator = allocator;
        this.resolution = resolution;
        this.drops = drops;
        this.offset = offset;
    }

    public String id() { return this.id; }
    public double range() { return this.range; }
    public double height() { return this.height; }
    public int minX() { return this.minX; }
    public int minY() { return this.minY; }
    public int minZ() { return this.minZ; }
    public int maxX() { return this.maxX; }
    public int maxY() { return this.maxY; }
    public int maxZ() { return this.maxZ; }
    public float radius() { return this.radius; }
    public float damage() { return this.damage; }
    public double nodeDist() { return this.nodeDist; }
    public float rangeMod() { return this.rangeMod; }
    public BombExplosion.Allocator allocator() { return this.allocator; }
    public int resolution() { return this.resolution; }
    public BombExplosion.DropMode drops() { return this.drops; }
    /** {@code BlockAllocatorWater} mines: the original naval mine exploded at {@code +5/+5/+5}. */
    public double offset() { return this.offset; }

    /** {@code Landmine.explode}; the block has already been removed. */
    public void explode(Level level, BlockPos pos) {
        double x = pos.getX() + 0.5D + this.offset;
        double y = pos.getY() + 0.5D + this.offset;
        double z = pos.getZ() + 0.5D + this.offset;
        BombExplosion.hurtSmooth(level, null, x, y, z, this.radius, this.rangeMod, this.damage,
                this.nodeDist);
        if (this.resolution > 0) {
            BombExplosion.blast(level, null, x, y, z, this.radius, this.resolution, this.drops, false,
                    false, 0, this.allocator);
        } else {
            BombExplosion.effects(level, x, y, z, this.radius);
        }
        if (this == FAT) Guns8Impacts.incrementRad(level, pos.getX() + 0.5D, pos.getY() + 0.5D,
                pos.getZ() + 0.5D, 1.5F);
    }
}
