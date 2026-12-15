package com.hbm.port.radiation;

import com.hbm.port.config.HbmConfig;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Per-level port of {@code ChunkRadiationHandlerSimple}: a {@code Map<ChunkPos, Float>} where each
 * chunk holds the ambient radiation in RAD/s.
 *
 * <p>1.7.10 wrote the float into every chunk's NBT under {@code hfr_simple_radiation} and dropped
 * the map entry when the chunk unloaded. 1.20.1 has no supported hook to write arbitrary chunk
 * NBT without a mixin, so the same per-chunk floats are kept in a level {@link SavedData} and
 * serialized as a list of {@code {x, z, hfr_simple_radiation}} compounds. The original key name is
 * deliberately kept per entry. A consequence is that entries are not discarded on chunk unload:
 * they stay in the level data and keep taking part in diffusion, whereas the original froze a
 * chunk's value in its chunk NBT until that chunk loaded again. The deviation is documented in
 * {@code merge/rad/NOTES.md}.</p>
 *
 * <p>Diffusion is a literal copy of {@code updateSystem}: a snapshot is diffused one step into
 * all eight neighbours and the chunk itself, with shares 0.6 / 0.075 / 0.025, and each addition
 * into an already present key is followed by {@code value * 0.99 - 0.05}, clamped to
 * {@code 0..100000}. The original iterated a {@link HashMap}; the iteration order of overlapping
 * contributions is therefore not defined there either.</p>
 */
public final class RadiationData extends SavedData {
    public static final String DATA_NAME = "hbm_simple_radiation";
    public static final String NBT_CHUNKS = "chunks";
    public static final String NBT_X = "x";
    public static final String NBT_Z = "z";
    public static final String NBT_RADIATION = "hfr_simple_radiation";

    private static final float MAX_RADIATION = RadiationConfig.MAX_CHUNK_RADIATION;
    private static final RadiationData CLIENT = new RadiationData();

    private final Map<Long, Float> radiation = new HashMap<>();

    /** The level's data, or a detached client-side instance for a client level. */
    public static RadiationData get(Level level) {
        if (level instanceof ServerLevel server) {
            return server.getDataStorage().computeIfAbsent(RadiationData::load, RadiationData::new, DATA_NAME);
        }
        return CLIENT;
    }

    public static float get(Level level, int x, int y, int z) {
        return getChunk(level, x >> 4, z >> 4);
    }

    public static float getChunk(Level level, int chunkX, int chunkZ) {
        if (!HbmConfig.enableChunkRads()) return 0F;
        return get(level).getChunkValue(chunkX, chunkZ);
    }

    /** Instance lookup used by the NBT round-trip tests and by {@link #getChunk(Level, int, int)}. */
    public float getChunkValue(int chunkX, int chunkZ) {
        Float rad = radiation.get(ChunkPos.asLong(chunkX, chunkZ));
        return rad == null ? 0F : Mth.clamp(rad, 0F, MAX_RADIATION);
    }

    public static void set(Level level, int x, int y, int z, float rad) {
        setChunk(level, x >> 4, z >> 4, rad);
    }

    public static void setChunk(Level level, int chunkX, int chunkZ, float rad) {
        if (!HbmConfig.enableChunkRads()) return;
        RadiationData data = get(level);
        data.radiation.put(ChunkPos.asLong(chunkX, chunkZ), Mth.clamp(rad, 0F, MAX_RADIATION));
        data.setDirty();
    }

    public static void increment(Level level, int x, int y, int z, float rad) {
        set(level, x, y, z, get(level, x, y, z) + rad);
    }

    public static void decrement(Level level, int x, int y, int z, float rad) {
        set(level, x, y, z, Math.max(get(level, x, y, z) - rad, 0F));
    }

    public static void tick(Level level) {
        get(level).tick();
    }

    /** One diffusion step, exactly the body of {@code ChunkRadiationHandlerSimple.updateSystem}. */
    public void tick() {
        if (!HbmConfig.enableChunkRads()) return;
        Map<Long, Float> buff = new HashMap<>(radiation);
        radiation.clear();

        for (Map.Entry<Long, Float> chunk : buff.entrySet()) {
            float value = chunk.getValue();
            if (value == 0F) continue;

            long key = chunk.getKey();
            int chunkX = ChunkPos.getX(key);
            int chunkZ = ChunkPos.getZ(key);

            for (int i = -1; i <= 1; i++) {
                for (int j = -1; j <= 1; j++) {
                    int type = Math.abs(i) + Math.abs(j);
                    float percent = type == 0 ? 0.6F : type == 1 ? 0.075F : 0.025F;
                    long newKey = ChunkPos.asLong(chunkX + i, chunkZ + j);

                    if (buff.containsKey(newKey)) {
                        float current = radiation.getOrDefault(newKey, 0F);
                        float newRad = current + value * percent;
                        radiation.put(newKey, Mth.clamp(newRad * 0.99F - 0.05F, 0F, MAX_RADIATION));
                    } else {
                        radiation.put(newKey, value * percent);
                    }
                }
            }
        }

        if (!buff.isEmpty()) setDirty();
    }

    /** Test/reset helper; not part of the original API. */
    public void clear() {
        radiation.clear();
        setDirty();
    }

    /** Test/diagnostic helper; not part of the original API. */
    public int entryCount() {
        return radiation.size();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<Long, Float> entry : radiation.entrySet()) {
            CompoundTag chunk = new CompoundTag();
            chunk.putInt(NBT_X, ChunkPos.getX(entry.getKey()));
            chunk.putInt(NBT_Z, ChunkPos.getZ(entry.getKey()));
            chunk.putFloat(NBT_RADIATION, entry.getValue());
            list.add(chunk);
        }
        tag.put(NBT_CHUNKS, list);
        return tag;
    }

    public static RadiationData load(CompoundTag tag) {
        RadiationData data = new RadiationData();
        ListTag list = tag.getList(NBT_CHUNKS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag chunk = list.getCompound(i);
            data.radiation.put(ChunkPos.asLong(chunk.getInt(NBT_X), chunk.getInt(NBT_Z)),
                    Mth.clamp(chunk.getFloat(NBT_RADIATION), 0F, MAX_RADIATION));
        }
        return data;
    }
}
