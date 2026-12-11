package com.hbm.port.api.tile;

/** Port of api.hbm.tile.IHeatSource. */
public interface IHeatSource {
    int getHeatStored();

    /** Removes heat from the system; implementations must clamp at zero. */
    void useUpHeat(int heat);
}
