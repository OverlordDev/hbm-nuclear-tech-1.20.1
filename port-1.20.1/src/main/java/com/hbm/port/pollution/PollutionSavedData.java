package com.hbm.port.pollution;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Port of {@code PollutionHandler.PollutionPerWorld}: the per-dimension pollution grid.
 *
 * <p>The original kept one {@code hbmpollution.dat} per world directory with a list of chunk
 * cells; 1.7.10 worlds had one file per dimension, so the port uses the per-level
 * {@link net.minecraft.world.level.storage.DimensionDataStorage} with the same file stem
 * {@code hbmpollution} (Minecraft appends {@code .dat}). The NBT layout is the original one: an
 * {@code entries} list of compounds with {@code chunkX}, {@code chunkZ} and the four float keys.
 * Cells are keyed by {@link ChunkPos#asLong(int, int)}, which is the same 64-block grid the
 * original addressed with {@code x >> 6}, {@code z >> 6}.</p>
 */
public class PollutionSavedData extends SavedData {
    public static final String DATA_NAME = "hbmpollution";

    public final HashMap<Long, PollutionData> pollution = new HashMap<>();

    public PollutionSavedData() { }

    public static PollutionSavedData load(CompoundTag tag) {
        PollutionSavedData data = new PollutionSavedData();
        ListTag list = tag.getList("entries", 10);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int chunkX = entry.getInt("chunkX");
            int chunkZ = entry.getInt("chunkZ");
            data.pollution.put(ChunkPos.asLong(chunkX, chunkZ), PollutionData.fromNBT(entry));
        }
        return data;
    }

    public static PollutionSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(PollutionSavedData::load, PollutionSavedData::new, DATA_NAME);
    }

    /** The cell of a chunk, created on first use like the original {@code getPollutionData} path. */
    public PollutionData getOrCreate(int chunkX, int chunkZ) {
        long key = ChunkPos.asLong(chunkX, chunkZ);
        PollutionData data = this.pollution.get(key);
        if (data == null) {
            data = new PollutionData();
            this.pollution.put(key, data);
            this.setDirty();
        }
        return data;
    }

    public PollutionData getCell(int chunkX, int chunkZ) {
        return this.pollution.get(ChunkPos.asLong(chunkX, chunkZ));
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<Long, PollutionData> entry : this.pollution.entrySet()) {
            ChunkPos pos = new ChunkPos(entry.getKey());
            CompoundTag nbt = new CompoundTag();
            nbt.putInt("chunkX", pos.x);
            nbt.putInt("chunkZ", pos.z);
            entry.getValue().toNBT(nbt);
            list.add(nbt);
        }
        tag.put("entries", list);
        return tag;
    }
}
