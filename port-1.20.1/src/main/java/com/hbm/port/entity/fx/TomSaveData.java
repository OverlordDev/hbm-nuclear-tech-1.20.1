package com.hbm.port.entity.fx;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Port of {@code TomSaveData}: the per-world {@code impactData} record with {@code dust},
 * {@code fire} and {@code impact} flags. Stored through {@link ServerLevel#getDataStorage()}
 * under the original key.
 */
public final class TomSaveData extends SavedData {
    public static final String KEY = "impactData";
    public float dust;
    public float fire;
    public boolean impact;

    public static TomSaveData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TomSaveData::load, TomSaveData::new, KEY);
    }

    public static TomSaveData load(CompoundTag tag) {
        TomSaveData data = new TomSaveData();
        data.dust = tag.getFloat("dust");
        data.fire = tag.getFloat("fire");
        data.impact = tag.getBoolean("impact");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putFloat("dust", this.dust);
        tag.putFloat("fire", this.fire);
        tag.putBoolean("impact", this.impact);
        return tag;
    }
}
