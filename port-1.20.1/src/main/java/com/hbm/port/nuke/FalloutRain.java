package com.hbm.port.nuke;

import com.hbm.port.config.HbmConfig;
import com.hbm.port.radiation.RadiationData;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.entity.effect.EntityFalloutRain}: the entity the MK5 explosion spawns
 * after its destruction pass. It walks the chunk spiral around the blast center and "stomps" the
 * surface of every column:
 *
 * <ul>
 *   <li>the fallout layer is placed on top of the first solid block when
 *       {@code rand < 0.1 - ((dist / 100) - 0.7)^2}, with the original 1.7.10
 *       {@code canPlaceBlockAt} rule of the fallout block;</li>
 *   <li>within 65% of the radius every flammable surface block has a 1 in 5 chance to catch fire
 *       above itself;</li>
 *   <li>volcano cores are converted into rad volcano cores;</li>
 *   <li>the column is abandoned after three consecutive solid blocks.</li>
 * </ul>
 *
 * <p>Deviations, all documented in {@code merge/nuke/NOTES.md}:</p>
 * <ul>
 *   <li>{@code FalloutConfigJSON} is not ported, so the configurable block conversions
 *       (grass to waste earth, sand to trinitite, ore scorching, ...) are omitted; only the
 *       fallout layer, the fire and the volcano core conversion remain.</li>
 *   <li>{@code EntityFallingBlockNT} is not ported, so the falling block branch is omitted.</li>
 *   <li>crater biomes ({@code WorldUtil.setBiome}, {@code BiomeGenCraterBase}) are not ported.</li>
 *   <li>the original rendered falling ash particles client side; this port has no renderer, which
 *       is the documented visual reduction of the slice.</li>
 *   <li>{@code BombConfig.mk5} / {@code fDelay} are the original 50 ms / 4 tick constants.</li>
 * </ul>
 */
public class FalloutRain extends Entity {
    private static final EntityDataAccessor<Integer> DATA_SCALE =
            SynchedEntityData.defineId(FalloutRain.class, EntityDataSerializers.INT);

    private boolean firstTick = true;
    private int tickDelay = HbmConfig.falloutDelay();
    private final List<Long> chunksToProcess = new ArrayList<>();
    private final List<Long> outerChunksToProcess = new ArrayList<>();
    private final ForcedChunkTicket chunkTicket = new ForcedChunkTicket(this);

    public FalloutRain(EntityType<? extends FalloutRain> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public FalloutRain(EntityType<? extends FalloutRain> type, Level level, int scale) {
        this(type, level);
        this.setScale(scale);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;

        long start = System.currentTimeMillis();

        if (this.firstTick) {
            if (this.chunksToProcess.isEmpty() && this.outerChunksToProcess.isEmpty()) this.gatherChunks();
            this.firstTick = false;
        }

        if (this.tickDelay == 0) {
            this.tickDelay = HbmConfig.falloutDelay();

            while (System.currentTimeMillis() < start + HbmConfig.mk5()) {
                if (!this.chunksToProcess.isEmpty()) {
                    long chunkPos = this.chunksToProcess.remove(this.chunksToProcess.size() - 1);
                    this.processChunk(ChunkPos.getX(chunkPos), ChunkPos.getZ(chunkPos), true);
                } else if (!this.outerChunksToProcess.isEmpty()) {
                    long chunkPos = this.outerChunksToProcess.remove(this.outerChunksToProcess.size() - 1);
                    this.processChunk(ChunkPos.getX(chunkPos), ChunkPos.getZ(chunkPos), false);
                } else {
                    this.clearChunkLoader();
                    this.discard();
                    break;
                }
            }
        }

        this.tickDelay--;
    }

    private void processChunk(int chunkPosX, int chunkPosZ, boolean inner) {
        for (int x = chunkPosX << 4; x < (chunkPosX << 4) + 16; x++) {
            for (int z = chunkPosZ << 4; z < (chunkPosZ << 4) + 16; z++) {
                double distance = Math.hypot(x - this.getX(), z - this.getZ());
                if (!inner && distance > this.getScale()) continue;
                this.stomp(x, z, distance * 100D / this.getScale());
            }
        }
        RadiationData.increment(this.level(), chunkPosX << 4, 0, chunkPosZ << 4, NukeConfig.FALLOUT_CHUNK_RAD);
    }

    /** {@code gatherChunks}: the original chunk spiral with its 20 * radius / 32 angular step. */
    private void gatherChunks() {
        Set<Long> chunks = new LinkedHashSet<>();
        Set<Long> outerChunks = new LinkedHashSet<>();
        int outerRange = this.getScale();
        int adjustedMaxAngle = 20 * outerRange / 32;

        for (int angle = 0; angle <= adjustedMaxAngle; angle++) {
            double rot = angle * Math.PI / 180D / (adjustedMaxAngle / 360D);
            double x = Math.cos(rot) * outerRange;
            double z = Math.sin(rot) * outerRange;
            outerChunks.add(ChunkPos.asLong((int) (this.getX() + x) >> 4, (int) (this.getZ() + z) >> 4));
        }
        for (int distance = 0; distance <= outerRange; distance += 8) {
            for (int angle = 0; angle <= adjustedMaxAngle; angle++) {
                double rot = angle * Math.PI / 180D / (adjustedMaxAngle / 360D);
                double x = Math.cos(rot) * distance;
                double z = Math.sin(rot) * distance;
                long chunkCoord = ChunkPos.asLong((int) (this.getX() + x) >> 4, (int) (this.getZ() + z) >> 4);
                if (!outerChunks.contains(chunkCoord)) chunks.add(chunkCoord);
            }
        }

        this.chunksToProcess.addAll(chunks);
        this.outerChunksToProcess.addAll(outerChunks);
        Collections.reverse(this.chunksToProcess);
        Collections.reverse(this.outerChunksToProcess);
    }

    /**
     * {@code stomp(x, z, dist)}: one surface column. {@code dist} is the original percentage
     * distance (0..100) of the column from the blast center.
     */
    void stomp(int x, int z, double dist) {
        int depth = 0;

        for (int y = this.level().getMaxBuildHeight() - 1; y >= this.level().getMinBuildHeight(); y--) {
            if (depth >= 3) return;

            BlockPos pos = new BlockPos(x, y, z);
            BlockState state = this.level().getBlockState(pos);

            if (state.isAir() || state.is(NukeRegistration.FALLOUT.get())) continue;

            if (state.is(NukeRegistration.VOLCANO_CORE.get())) {
                this.level().setBlockAndUpdate(pos, NukeRegistration.VOLCANO_RAD_CORE.get().defaultBlockState());
                continue;
            }

            BlockPos above = pos.above();
            BlockState aboveState = this.level().getBlockState(above);

            if (depth == 0 && (aboveState.isAir() || (aboveState.canBeReplaced() && !aboveState.liquid()))) {
                double d = dist / 100D;
                double chance = 0.1D - Math.pow(d - 0.7D, 2D);
                if (chance >= this.random.nextDouble()
                        && ((FalloutBlock) NukeRegistration.FALLOUT.get()).canPlaceAt(this.level(), above)) {
                    this.setBlock(above, NukeRegistration.FALLOUT.get().defaultBlockState());
                }
            }

            if (dist < 65D && state.isFlammable(this.level(), pos, Direction.UP)) {
                if (this.random.nextInt(5) == 0 && this.level().isEmptyBlock(above)) {
                    this.setBlock(above, BaseFireBlock.getState(this.level(), above));
                }
            }

            if (state.isSolidRender(this.level(), pos)) depth++;
        }
    }

    /** The original percentage chance of the fallout layer for a column at {@code dist} percent. */
    public static double falloutChance(double dist) {
        double d = dist / 100D;
        return 0.1D - Math.pow(d - 0.7D, 2D);
    }

    public void setBlock(BlockPos pos, BlockState state) {
        this.level().setBlock(pos, state, 3);
    }

    public int getScale() {
        int scale = this.entityData.get(DATA_SCALE);
        return scale == 0 ? 1 : scale;
    }

    public void setScale(int scale) {
        this.entityData.set(DATA_SCALE, scale);
    }

    public void loadChunk(int chunkX, int chunkZ) {
        this.chunkTicket.load(chunkX, chunkZ);
    }

    public void clearChunkLoader() {
        this.chunkTicket.clear();
    }

    /** Test and diagnostic hook: the chunks still waiting to be stomped. */
    public int pendingChunks() {
        return this.chunksToProcess.size() + this.outerChunksToProcess.size();
    }

    @Override
    public void remove(RemovalReason reason) {
        this.clearChunkLoader();
        super.remove(reason);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_SCALE, 0);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("scale", this.getScale());
        tag.putLongArray("chunks", this.writeChunks(this.chunksToProcess));
        tag.putLongArray("outerChunks", this.writeChunks(this.outerChunksToProcess));
        tag.putInt("tickDelay", this.tickDelay);
        tag.putBoolean("firstTick", this.firstTick);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.setScale(tag.getInt("scale"));
        this.readChunks(tag.getLongArray("chunks"), this.chunksToProcess);
        this.readChunks(tag.getLongArray("outerChunks"), this.outerChunksToProcess);
        this.tickDelay = tag.contains("tickDelay") ? tag.getInt("tickDelay") : HbmConfig.falloutDelay();
        this.firstTick = !tag.contains("firstTick") || tag.getBoolean("firstTick");
    }

    /** The original wrote the chunk list as an int pair array; 1.20.1 stores the packed longs. */
    private long[] writeChunks(Collection<Long> coords) {
        long[] data = new long[coords.size()];
        int i = 0;
        for (long coord : coords) data[i++] = coord;
        return data;
    }

    private void readChunks(long[] data, List<Long> target) {
        for (long coord : data) target.add(coord);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isAttackable() { return false; }
}
