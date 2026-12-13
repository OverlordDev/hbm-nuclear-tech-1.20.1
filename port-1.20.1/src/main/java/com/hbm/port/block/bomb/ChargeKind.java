package com.hbm.port.block.bomb;

import net.minecraft.world.level.Level;

/**
 * The four timed charges of {@code BlockChargeBase}, with the original 1.7.10 explosion settings:
 *
 * <table>
 *   <tr><th>block</th><th>radius</th><th>allocator</th><th>drops</th><th>entity damage</th></tr>
 *   <tr><td>charge_dynamite</td><td>4</td><td>16</td><td>1/size</td><td>yes</td></tr>
 *   <tr><td>charge_miner</td><td>4</td><td>16</td><td>all</td><td>no (NOHURT)</td></tr>
 *   <tr><td>charge_c4</td><td>15</td><td>32</td><td>none</td><td>yes</td></tr>
 *   <tr><td>charge_semtex</td><td>10</td><td>32</td><td>all, Fortune III</td><td>no</td></tr>
 * </table>
 */
public enum ChargeKind {
    DYNAMITE("charge_dynamite", 4F, 16, BombExplosion.DropMode.NORMAL, true, 0),
    MINER("charge_miner", 4F, 16, BombExplosion.DropMode.ALL, false, 0),
    C4("charge_c4", 15F, 32, BombExplosion.DropMode.NONE, true, 0),
    SEMTEX("charge_semtex", 10F, 32, BombExplosion.DropMode.ALL, false, 3);

    private final String id;
    private final float radius;
    private final int resolution;
    private final BombExplosion.DropMode drops;
    private final boolean damagesEntities;
    private final int fortune;

    ChargeKind(String id, float radius, int resolution, BombExplosion.DropMode drops,
            boolean damagesEntities, int fortune) {
        this.id = id;
        this.radius = radius;
        this.resolution = resolution;
        this.drops = drops;
        this.damagesEntities = damagesEntities;
        this.fortune = fortune;
    }

    public String id() { return this.id; }
    public float radius() { return this.radius; }
    public int resolution() { return this.resolution; }
    public BombExplosion.DropMode drops() { return this.drops; }
    public boolean damagesEntities() { return this.damagesEntities; }
    public int fortune() { return this.fortune; }

    /** {@code BlockCharge*Base.explode}: the block itself was already removed by the caller. */
    public void explode(Level level, double x, double y, double z) {
        BombExplosion.standard(level, null, x, y, z, this.radius, this.resolution, this.drops,
                this.damagesEntities, false, this.fortune);
    }
}
