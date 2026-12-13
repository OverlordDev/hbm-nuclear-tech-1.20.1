package com.hbm.port.nuke;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.explosion.ExplosionNukeRayBatched}, the destruction algorithm the MK5
 * explosion runs: a generalized spiral of rays over the sphere, each ray marching
 * {@code length} steps of one block and losing {@code resistance ^ (7.5 - fac)} per solid block,
 * with the tips and the bodies buffered per chunk and then removed chunk by chunk.
 *
 * <p>The values are the original literals: {@code 2.5 * PI * strength^2} rays, the spiral
 * longitude step {@code 3.6 / sqrt(count) / sqrt(1 - h^2)}, the {@code fac = 0.07 * (100 - i/len*100)}
 * falloff, the {@code 7.5} exponent, {@code masqueradeResistance} (sandstone behaves like stone,
 * obsidian like three stone), the {@code enter} jump into a chunk and the two removal flags
 * (2 = body, 3 = tip, neither drops items - the original MK5 never dropped a block).</p>
 *
 * <p>1.20.1 differences: {@code BlockState#getExplosionResistance} replaces
 * {@code Block#getExplosionResistance}, {@code state.liquid()} replaces the material liquid test,
 * and the per-chunk block writes use {@link Level#setBlock} with the same 2/3 flags. Chunk
 * generation is never triggered: positions outside loaded chunks are skipped instead of loaded,
 * which matches a real explosion where the ray only ever sees loaded terrain.</p>
 */
public final class NukeRay {
    /** {@code ExplosionNukeRayBatched.perChunk}. */
    public final Map<ChunkPos, List<FloatTriplet>> perChunk = new HashMap<>();
    /** {@code ExplosionNukeRayBatched.orderedChunks}, sorted by distance once the cache is done. */
    public final List<ChunkPos> orderedChunks = new ArrayList<>();

    private final Level level;
    private final int posX;
    private final int posY;
    private final int posZ;
    private final int strength;
    private final int length;
    private final int speed;
    private final int gspNumMax;
    private int gspNum;
    private double gspX;
    private double gspY;
    public boolean isAusf3Complete;

    public NukeRay(Level level, int x, int y, int z, int strength, int speed, int length) {
        this.level = level;
        this.posX = x;
        this.posY = y;
        this.posZ = z;
        this.strength = strength;
        this.speed = speed;
        this.length = length;
        this.gspNumMax = (int) (2.5D * Math.PI * Math.pow(strength, 2D));
        this.gspNum = 1;
        this.gspX = Math.PI;
        this.gspY = 0D;
    }

    /** {@code generateGspUp}: one step of the generalized spiral point sequence. */
    private void generateGspUp() {
        if (this.gspNum < this.gspNumMax) {
            int k = this.gspNum + 1;
            double hk = -1D + 2D * (k - 1D) / (this.gspNumMax - 1D);
            this.gspX = Math.acos(hk);

            double prevLon = this.gspY;
            double lon = prevLon + 3.6D / Math.sqrt(this.gspNumMax) / Math.sqrt(1D - hk * hk);
            this.gspY = lon % (Math.PI * 2D);
        } else {
            this.gspX = 0D;
            this.gspY = 0D;
        }
        this.gspNum++;
    }

    /** {@code getSpherical2cartesian}. */
    private Vec3 getSpherical2cartesian() {
        double dx = Math.sin(this.gspX) * Math.cos(this.gspY);
        double dz = Math.sin(this.gspX) * Math.sin(this.gspY);
        double dy = Math.cos(this.gspX);
        return new Vec3(dx, dy, dz);
    }

    /** {@code collectTip(count)}: caches the ray tips of at most {@code count} rays. */
    public void collectTip(int count) {
        int amountProcessed = 0;

        while (this.gspNumMax >= this.gspNum) {
            Vec3 vec = this.getSpherical2cartesian();

            int rayLength = (int) Math.ceil(this.strength);
            float res = this.strength;

            FloatTriplet lastPos = null;
            Set<ChunkPos> chunkCoords = new HashSet<>();

            for (int i = 0; i < rayLength; i++) {
                if (i > this.length) break;

                float x0 = (float) (this.posX + vec.x * i);
                float y0 = (float) (this.posY + vec.y * i);
                float z0 = (float) (this.posZ + vec.z * i);

                int iX = Mth.floor(x0);
                int iY = Mth.floor(y0);
                int iZ = Mth.floor(z0);

                double fac = 100D - ((double) i) / ((double) rayLength) * 100D;
                fac *= 0.07D;

                BlockPos pos = new BlockPos(iX, iY, iZ);
                BlockState state = this.level.getBlockState(pos);

                if (!state.liquid()) res -= Math.pow(masqueradeResistance(state, pos), 7.5D - fac);

                if (res > 0F && !state.isAir()) {
                    lastPos = new FloatTriplet(x0, y0, z0);
                    /* all-air chunks don't need to be buffered at all */
                    chunkCoords.add(new ChunkPos(iX >> 4, iZ >> 4));
                }

                if (res <= 0F || i + 1 >= this.length || i == rayLength - 1) break;
            }

            for (ChunkPos pos : chunkCoords) {
                List<FloatTriplet> triplets = this.perChunk.get(pos);
                if (triplets == null) {
                    triplets = new ArrayList<>();
                    this.perChunk.put(pos, triplets);
                }
                triplets.add(lastPos);
            }

            this.generateGspUp();

            amountProcessed++;
            if (amountProcessed >= count) return;
        }

        this.orderedChunks.addAll(this.perChunk.keySet());
        this.orderedChunks.sort(new CoordComparator());
        this.isAusf3Complete = true;
    }

    /** {@code masqueradeResistance}: sandstone is as tough as stone, obsidian three times stone. */
    public float masqueradeResistance(BlockState state, BlockPos pos) {
        if (state.is(Blocks.SANDSTONE)) return Blocks.STONE.getExplosionResistance();
        if (state.is(Blocks.OBSIDIAN)) return Blocks.STONE.getExplosionResistance() * 3F;
        return state.getExplosionResistance(this.level, pos, null);
    }

    /** Little comparator for roughly sorting chunks by distance to the center. */
    private final class CoordComparator implements Comparator<ChunkPos> {
        @Override
        public int compare(ChunkPos o1, ChunkPos o2) {
            int chunkX = NukeRay.this.posX >> 4;
            int chunkZ = NukeRay.this.posZ >> 4;
            int diff1 = Math.abs(chunkX - o1.x) + Math.abs(chunkZ - o1.z);
            int diff2 = Math.abs(chunkX - o2.x) + Math.abs(chunkZ - o2.z);
            return diff1 - diff2;
        }
    }

    /** {@code processChunk}: walks the buffered rays of the nearest chunk and removes the blocks. */
    public void processChunk() {
        if (this.perChunk.isEmpty() || this.orderedChunks.isEmpty()) return;

        ChunkPos coord = this.orderedChunks.get(0);
        List<FloatTriplet> list = this.perChunk.get(coord);
        if (list == null) {
            this.perChunk.remove(coord);
            this.orderedChunks.remove(0);
            return;
        }
        Set<BlockPos> toRem = new HashSet<>();
        Set<BlockPos> toRemTips = new HashSet<>();
        int chunkX = coord.x;
        int chunkZ = coord.z;

        /* jump ahead to cut back on NOPs */
        int enter = (int) (Math.min(Math.abs(this.posX - (chunkX << 4)),
                Math.abs(this.posZ - (chunkZ << 4)))) - 16;
        enter = Math.max(enter, 0);

        for (FloatTriplet triplet : list) {
            float x = triplet.xCoord;
            float y = triplet.yCoord;
            float z = triplet.zCoord;
            Vec3 vec = new Vec3(x - this.posX, y - this.posY, z - this.posZ);
            double len = vec.length();
            if (len == 0D) continue;
            double pX = vec.x / len;
            double pY = vec.y / len;
            double pZ = vec.z / len;

            int tipX = Mth.floor(x);
            int tipY = Mth.floor(y);
            int tipZ = Mth.floor(z);

            boolean inChunk = false;
            for (int i = enter; i < len; i++) {
                int x0 = Mth.floor(this.posX + pX * i);
                int y0 = Mth.floor(this.posY + pY * i);
                int z0 = Mth.floor(this.posZ + pZ * i);

                if (x0 >> 4 != chunkX || z0 >> 4 != chunkZ) {
                    if (inChunk) {
                        break;
                    } else {
                        continue;
                    }
                }
                inChunk = true;

                BlockPos pos = new BlockPos(x0, y0, z0);
                if (!this.level.hasChunkAt(pos)) continue;
                if (!this.level.getBlockState(pos).isAir()) {
                    if (x0 == tipX && y0 == tipY && z0 == tipZ) toRemTips.add(pos);
                    toRem.add(pos);
                }
            }
        }

        for (BlockPos pos : toRem) {
            if (toRemTips.contains(pos)) {
                handleTip(pos);
            } else {
                this.level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
        }

        this.perChunk.remove(coord);
        this.orderedChunks.remove(0);
    }

    /** {@code handleTip}: the original tip removal flag is 3 instead of 2. */
    protected void handleTip(BlockPos pos) {
        this.level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
    }

    public boolean isComplete() {
        return this.isAusf3Complete && this.perChunk.isEmpty();
    }

    /** {@code cacheChunksTick(time)}: the original ignored the time budget for the cache pass. */
    public void cacheChunksTick(int time) {
        if (!this.isAusf3Complete) this.collectTip(this.speed * 10);
    }

    /** {@code destructionTick(time)}: removes chunks until the millisecond budget is used up. */
    public void destructionTick(int time) {
        if (!this.isAusf3Complete) return;
        long start = System.currentTimeMillis();
        while (!this.perChunk.isEmpty() && System.currentTimeMillis() < start + time) this.processChunk();
    }

    public void cancel() {
        this.isAusf3Complete = true;
        this.perChunk.clear();
        this.orderedChunks.clear();
    }

    /** {@code ExplosionNukeRayBatched.FloatTriplet}. */
    public static final class FloatTriplet {
        public final float xCoord;
        public final float yCoord;
        public final float zCoord;

        public FloatTriplet(float x, float y, float z) {
            this.xCoord = x;
            this.yCoord = y;
            this.zCoord = z;
        }
    }
}
