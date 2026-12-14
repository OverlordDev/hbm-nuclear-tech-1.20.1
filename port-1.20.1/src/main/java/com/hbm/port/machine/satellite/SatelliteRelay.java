package com.hbm.port.machine.satellite;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.saveddata.satellites.SatelliteRelay}: a marker satellite whose
 * {@code relay <dimension> <channel> <message...>} command rebroadcast the message on the target
 * dimension's RTTY channel.
 *
 * <p>The RTTY system ({@code com.hbm.tileentity.network.RTTYSystem}) is not ported, so the command
 * handler is deliberately empty: there is no channel to broadcast on and inventing one would be a
 * new mechanism rather than a port. The type name, item line and command name are kept so a later
 * RTTY slice can wire {@link #CMD_RELAY} to the original {@code RTTYSystem.broadcast}.</p>
 */
public class SatelliteRelay extends SatelliteBase {
    public static final String CMD_RELAY = "relay";

    public SatelliteRelay() { super(5, "DIMENSIONAL_RELAY"); }

    @Override
    public List<Component> getInfo(Level level) {
        List<Component> info = new ArrayList<>();
        info.add(itemName(SatelliteType.RELAY));
        return info;
    }
}
