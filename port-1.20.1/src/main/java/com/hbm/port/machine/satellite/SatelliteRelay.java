package com.hbm.port.machine.satellite;

import com.hbm.port.api.rtty.ROR;
import com.hbm.port.api.rtty.RTTYSystem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.saveddata.satellites.SatelliteRelay}: a marker satellite whose
 * {@code relay <dimension> <channel> <message...>} command rebroadcasts the message on the target
 * dimension's RTTY channel. The dimension argument uses the legacy numeric ids mapped by
 * {@link RTTYSystem#worldByDimensionId}; unloaded/unmapped ids are a no-op like the original
 * {@code DimensionManager.getWorld} null check. Words after the channel are joined with spaces.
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

    /** {@code SatelliteRelay.onCommandImpl}: exact relay command semantics. */
    @Override
    public void onCommandImpl(Level level, String... command) {
        if (command == null || command.length <= 0) return;
        if (!command[0].equals(CMD_RELAY) || command.length <= 3) return;
        int dimension = ROR.parseInt(command[1]);
        String channel = command[2];
        Level targetWorld = level == null ? null : RTTYSystem.worldByDimensionId(level.getServer(), dimension);
        if (targetWorld == null) return;
        StringBuilder signal = new StringBuilder();
        for (int i = 3; i < command.length; i++) {
            if (i > 3) signal.append(' ');
            signal.append(command[i]);
        }
        RTTYSystem.broadcast(targetWorld, channel, signal.toString());
    }
}
