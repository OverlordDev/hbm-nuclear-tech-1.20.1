package com.hbm.port.machine.satellite;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.saveddata.satellites.SatelliteScanner}. The 1.7.10 class had no command
 * handler and no state of its own: the depth scan itself was implemented by the satellite GUI of
 * the link terminal, which is not part of this slice. The type name and the item line are the
 * complete original effect.
 */
public class SatelliteScanner extends SatelliteBase {
    public SatelliteScanner() { super(1, "DEPTH_SCANNER"); }

    @Override
    public List<Component> getInfo(Level level) {
        List<Component> info = new ArrayList<>();
        info.add(itemName(SatelliteType.SCANNER));
        return info;
    }
}
