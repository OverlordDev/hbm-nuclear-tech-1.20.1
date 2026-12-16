package com.hbm.port.block.radio;

import com.hbm.port.api.rtty.RTTYSystem;
import net.minecraft.world.level.Level;

/** Shared Redstone-over-Radio helper for the computing blocks. */
final class RadioBus {
    private RadioBus() { }

    /** {@code RTTYSystem.listen} including the original fresh {@code ping} to {@code pong} reply. */
    static RTTYSystem.RTTYChannel listen(Level level, String channel) {
        if (level == null || channel == null || channel.isEmpty()) return null;
        return RTTYSystem.listen(level, channel);
    }
}
