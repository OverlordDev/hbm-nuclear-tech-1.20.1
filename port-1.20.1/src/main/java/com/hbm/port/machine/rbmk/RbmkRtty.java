package com.hbm.port.machine.rbmk;

import com.hbm.port.api.rtty.RTTYSystem;
import net.minecraft.world.level.Level;

/**
 * Compatibility facade over {@link RTTYSystem} for the RBMK panels and older callers.
 *
 * <p>The partial bus that originally lived here has been folded into the shared API package:
 * queued signals, numeric aggregation, per-tick publication, timestamps, ping replies and the
 * stored channels are now the same objects used by radio torches, AUTOCAL, TELEX, RADIOREC,
 * satellite relays, the sat-link and the tracking radar. The old method signatures are kept
 * unchanged so existing panels and tests compile without edits.</p>
 */
public final class RbmkRtty {
    private RbmkRtty() { }

    /** {@code RTTYSystem.broadcast}: numeric signals on the same channel are added. */
    public static void broadcast(Level level, String channelName, Object signal) {
        RTTYSystem.broadcast(level, channelName, signal);
    }

    /** {@code RTTYSystem.updateBroadcastQueue}: publish every queued signal once per game tick. */
    public static void serverTick(Level level) {
        RTTYSystem.serverTick(level);
    }

    /** Unconditional publish, used by the panels when they are ticked directly. */
    public static void publish(Level level) {
        RTTYSystem.publish(level);
    }

    /** Raw channel lookup; the new API's {@link RTTYSystem#listen} also answers fresh pings. */
    public static Channel listen(Level level, String channelName) {
        return RTTYSystem.peek(level, channelName);
    }

    /** The original panel-side check: stale channels are discarded before reading the signal. */
    public static Channel listenFresh(Level level, String channelName) {
        Channel channel = listen(level, channelName);
        if (channel == null) return null;
        if (channel.timeStamp < level.getGameTime() - 1) return null;
        return channel;
    }

    public static int parseInt(Object signal) {
        String text = signal.toString();
        try {
            return Integer.parseInt(text);
        } catch (Exception ignored) {
            try {
                return (int) Math.round(Double.parseDouble(text));
            } catch (Exception ignoredAgain) {
                return 0;
            }
        }
    }

    public static long parseLong(Object signal) {
        String text = signal.toString();
        try {
            return Long.parseLong(text);
        } catch (Exception ignored) {
            try {
                return Math.round(Double.parseDouble(text));
            } catch (Exception ignoredAgain) {
                return 0L;
            }
        }
    }

    /**
     * Shared channel object of the old bus. The base fields are inherited by the API channel so
     * existing code can keep mutating {@code timeStamp}/{@code signal} through this type.
     */
    public static class Channel {
        public long timeStamp = -1;
        public Object signal;
    }
}
