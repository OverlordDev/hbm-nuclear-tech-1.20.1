package com.hbm.port.machine.rbmk;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.level.Level;

/**
 * The subset of {@code com.hbm.tileentity.network.RTTYSystem} that the RBMK control panels need.
 *
 * <p>The original broadcasts over a per-world channel map: a signal queued during a tick becomes
 * readable on the next tick with the current total world time, and a receiver only accepts a
 * channel whose timestamp is at most one tick old. This class keeps exactly that contract for
 * one {@link Level}; there is no radio dimension, no ROR parsing helper, no OpenComputers and no
 * test transmitter. Channels are plain strings and signals are plain objects, as in the
 * original.</p>
 */
public final class RbmkRtty {
    private static final Map<Level, Map<String, Channel>> BROADCAST = new WeakHashMap<>();
    private static final Map<Level, Map<String, Object>> PENDING = new WeakHashMap<>();
    private static final Map<Level, Long> LAST_PUBLISH = new WeakHashMap<>();

    private RbmkRtty() { }

    /** {@code RTTYSystem.broadcast}: numeric signals on the same channel are added. */
    public static void broadcast(Level level, String channelName, Object signal) {
        if (level == null || channelName == null || channelName.isEmpty() || signal == null) return;
        Map<String, Object> pending = PENDING.computeIfAbsent(level, key -> new HashMap<>());
        Object existing = pending.get(channelName);
        if (existing != null && isNumber(existing) && isNumber(signal)) {
            try {
                pending.put(channelName, Long.toString(Long.parseLong(signal.toString()) + Long.parseLong(existing.toString())));
                return;
            } catch (NumberFormatException ignored) { }
        }
        pending.put(channelName, signal);
    }

    /** {@code RTTYSystem.updateBroadcastQueue}: publish every queued signal once per game tick. */
    public static void serverTick(Level level) {
        if (level == null || level.isClientSide) return;
        long now = level.getGameTime();
        Long last = LAST_PUBLISH.get(level);
        if (last != null && last == now) return;
        LAST_PUBLISH.put(level, now);
        publish(level);
    }

    /** Unconditional publish, used by the panels when they are ticked directly. */
    public static void publish(Level level) {
        if (level == null) return;
        Map<String, Object> pending = PENDING.get(level);
        if (pending == null || pending.isEmpty()) return;
        Map<String, Channel> channels = BROADCAST.computeIfAbsent(level, key -> new HashMap<>());
        long time = level.getGameTime();
        for (Map.Entry<String, Object> entry : pending.entrySet()) {
            Channel channel = new Channel();
            channel.timeStamp = time;
            channel.signal = entry.getValue();
            channels.put(entry.getKey(), channel);
        }
        pending.clear();
    }

    /** {@code RTTYSystem.listen}; receivers apply the original one-tick freshness check. */
    public static Channel listen(Level level, String channelName) {
        if (level == null || channelName == null || channelName.isEmpty()) return null;
        Map<String, Channel> channels = BROADCAST.get(level);
        return channels == null ? null : channels.get(channelName);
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

    private static boolean isNumber(Object value) {
        try {
            Long.parseLong(value.toString());
            return true;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    public static final class Channel {
        public long timeStamp = -1;
        public Object signal;
    }
}
