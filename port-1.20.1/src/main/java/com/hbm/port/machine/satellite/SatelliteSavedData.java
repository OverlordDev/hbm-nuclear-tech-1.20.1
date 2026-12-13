package com.hbm.port.machine.satellite;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Port of {@code com.hbm.saveddata.SatelliteSavedData}: the per-dimension {@code satellites}
 * record with one satellite per frequency, the original NBT layout ({@code satCount},
 * {@code sat_id_<i>}, {@code sat_data_<i>}, {@code sat_freq_<i>}) and the original
 * {@code LinkedHashMap} insertion order.
 *
 * <p>1.7.10 stored this in {@code world.perWorldStorage}; the port uses the same per-level
 * {@code DimensionDataStorage}, so each dimension keeps its own orbit registry.</p>
 */
public class SatelliteSavedData extends SavedData {
    public static final String DATA_NAME = "satellites";

    public final LinkedHashMap<Integer, SatelliteBase> sats = new LinkedHashMap<>();

    public SatelliteSavedData() { }

    public static SatelliteSavedData load(CompoundTag tag) {
        SatelliteSavedData data = new SatelliteSavedData();
        int count = tag.getInt("satCount");
        for (int i = 0; i < count; i++) {
            SatelliteBase satellite = SatelliteRegistry.createFromId(tag.getInt("sat_id_" + i));
            if (satellite == null) continue;
            CompoundTag dataTag = tag.getCompound("sat_data_" + i);
            satellite.readFromNBT(dataTag);
            data.sats.put(tag.getInt("sat_freq_" + i), satellite);
        }
        return data;
    }

    /** The stored data of a level, created on first use like {@code SatelliteSavedData.getData}. */
    public static SatelliteSavedData get(Level level) {
        if (!(level instanceof ServerLevel server)) return new SatelliteSavedData();
        return server.getDataStorage().computeIfAbsent(SatelliteSavedData::load, SatelliteSavedData::new, DATA_NAME);
    }

    public boolean isFreqTaken(int freq) { return this.getSatFromFreq(freq) != null; }

    public SatelliteBase getSatFromFreq(int freq) { return this.sats.get(freq); }

    /** {@code XSatelliteRegistry.orbit} without the item-stack lookup; marks the data dirty. */
    public SatelliteBase put(int freq, SatelliteBase satellite) {
        SatelliteBase previous = this.sats.put(freq, satellite);
        this.setDirty();
        return previous;
    }

    public SatelliteBase remove(int freq) {
        SatelliteBase removed = this.sats.remove(freq);
        if (removed != null) this.setDirty();
        return removed;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("satCount", this.sats.size());
        int i = 0;
        for (Map.Entry<Integer, SatelliteBase> entry : this.sats.entrySet()) {
            CompoundTag data = new CompoundTag();
            entry.getValue().writeToNBT(data);
            tag.putInt("sat_id_" + i, entry.getValue().getID());
            tag.put("sat_data_" + i, data);
            tag.putInt("sat_freq_" + i, entry.getKey());
            i++;
        }
        return tag;
    }
}
