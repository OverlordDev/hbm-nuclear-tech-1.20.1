package com.hbm.port.block.radio;

import com.hbm.port.machine.rbmk.RbmkRtty;
import net.minecraft.world.level.Level;

/** Shared Redstone-over-Radio helper for the computing blocks. */
final class RadioBus {
    private RadioBus() { }

    /** {@code RTTYSystem.listen} including the original fresh {@code ping} to {@code pong} reply. */
    static RbmkRtty.Channel listen(Level level, String channel) {
        if (level == null || channel == null || channel.isEmpty()) return null;
        RbmkRtty.Channel chan = RbmkRtty.listen(level, channel);
        if (chan != null && chan.timeStamp >= level.getGameTime() - 1 && chan.signal != null
                && "ping".equalsIgnoreCase(chan.signal.toString())) {
            RbmkRtty.broadcast(level, channel, "pong");
        }
        return chan;
    }
}
