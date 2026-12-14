package com.hbm.port.machine.satellite;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.saveddata.satellites.SatelliteLunarMiner}: the same fifteen-minute mining
 * cycle as {@link SatelliteMiner} with the original lunar pool ({@code POOL_SAT_LUNAR}).
 */
public class SatelliteLunarMiner extends SatelliteMiner {
    static {
        registerCargo(SatelliteLunarMiner.class, SatelliteCargo.POOL_SAT_LUNAR);
    }

    public SatelliteLunarMiner() { super(7, "LUNAR_MINER"); }

    @Override
    public List<Component> getInfo(Level level) {
        List<Component> info = new ArrayList<>();
        info.add(itemName(SatelliteType.MINER_LUNAR));
        info.add(Component.translatable("satellite.minerprogress", Math.round(this.progress * 100D) + "%"));
        return info;
    }
}
