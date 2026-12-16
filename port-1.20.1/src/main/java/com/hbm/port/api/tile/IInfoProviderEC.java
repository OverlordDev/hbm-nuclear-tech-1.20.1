package com.hbm.port.api.tile;

import net.minecraft.nbt.CompoundTag;

/**
 * Port of {@code api.hbm.tile.IInfoProviderEC}: extra Energy Control data lines for a tile entity.
 * The 1.7.10 {@code NBTTagCompound} is the modern {@link CompoundTag}; key names are unchanged.
 */
public interface IInfoProviderEC {
    /** Adds any custom data that isn't covered by the standard energy and fluid implementations. */
    void provideExtraInfo(CompoundTag data);
}
