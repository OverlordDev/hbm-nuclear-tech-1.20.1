package com.hbm.port.api.rtty;

import com.hbm.port.api.rtty.NoteBuilder.Instrument;
import com.hbm.port.api.rtty.NoteBuilder.Note;
import com.hbm.port.api.rtty.NoteBuilder.Octave;
import com.hbm.port.config.HbmConfig;
import com.hbm.port.machine.rbmk.RbmkRtty;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

/**
 * Faithful 1.20.1 port of {@code com.hbm.tileentity.network.RTTYSystem} (Redstone-over-Radio).
 *
 * <p>Original contract kept exactly:</p>
 * <ul>
 *   <li>{@link #broadcast} queues one signal per channel per level; only the last non-numeric
 *       signal survives, while integral-number signals queued in the same tick are added as
 *       {@code long} and stored as a decimal string;</li>
 *   <li>{@link #updateBroadcastQueue(Level)} (the original server-tick PRE-phase publish) stamps
 *       every queued channel with the level game time, replaces the readable channel, clears the
 *       queue and publishes the musical test channel {@value #TEST_CHANNEL};</li>
 *   <li>{@link #listen} returns the stored channel whether fresh or stale, and queues
 *       {@code "pong"} when a fresh channel carries {@code "ping"} and {@code ROR_ALLOW_PING} is
 *       enabled; listeners apply their own {@code timeStamp >= time - 1} freshness check;</li>
 *   <li>channels are plain strings with no numeric range; satellite frequencies are parsed by
 *       their callers (0..100000) and radio torch GUIs cap channel length at 15 (10 for the
 *       counter) exactly as in the original;</li>
 *   <li>the bus is volatile like the original, no NBT is written by the original class.</li>
 * </ul>
 *
 * <p>Port extensions requested for this slice and documented as such: deterministic
 * subscribe/unsubscribe delivery in broadcast insertion order, an explicit NBT snapshot
 * ({@code channels} list of {@code name}/{@code timeStamp}/{@code signal}/{@code type}) and the
 * {@value #TEST_CHANNEL} melody. Existing {@link RbmkRtty} keeps its old API and delegates here,
 * so every already-ported radio torch, RBMK panel, AUTOCAL, TELEX, RADIOREC, sat-link and radar
 * shares this single bus.</p>
 */
public final class RTTYSystem {
    /** Original magic musical test channel, refreshed every publish. */
    public static final String TEST_CHANNEL = "2012-08-06";

    private static final Map<Level, Map<String, RTTYChannel>> BROADCAST = new WeakHashMap<>();
    private static final Map<Level, LinkedHashMap<String, Object>> NEW_MESSAGES = new WeakHashMap<>();
    private static final Map<Level, Long> LAST_PUBLISH = new WeakHashMap<>();
    private static final Map<Level, Map<String, List<RTTYSubscription>>> SUBSCRIBERS = new WeakHashMap<>();

    private RTTYSystem() { }

    /** Port of the nested {@code RTTYChannel}; extends the older RBMK holder so old callers share objects. */
    public static class Channel extends RbmkRtty.Channel {
        public boolean fresh(Level level) {
            return level != null && this.timeStamp >= level.getGameTime() - 1;
        }
    }

    /** Original class name kept as an alias subclass (published instances are this type). */
    public static class RTTYChannel extends Channel { }

    /** Original special signal markers used by telex/terminal code. */
    public enum RTTYSpecialSignal { BEGIN_TTY, STOP_TTY, PRINT_BUFFER }

    /** Whether fresh {@code ping} signals are answered with {@code pong} ({@code ROR_ALLOW_PING}). */
    public static boolean isPingAllowed() { return HbmConfig.rorAllowPing(); }

    /** Pushes a new signal to be used next publish. Only the last signal pushed is used. */
    public static void broadcast(Level level, String channelName, Object signal) {
        if (level == null || channelName == null || channelName.isEmpty() || signal == null) return;
        synchronized (RTTYSystem.class) {
            LinkedHashMap<String, Object> pending = NEW_MESSAGES.computeIfAbsent(level, key -> new LinkedHashMap<>());
            Object existing = pending.get(channelName);
            if (existing != null && isInteger(existing) && isInteger(signal)) {
                try {
                    long sum = Long.parseLong(signal.toString()) + Long.parseLong(existing.toString());
                    pending.put(channelName, Long.toString(sum));
                    return;
                } catch (NumberFormatException ignored) { }
            }
            pending.put(channelName, signal);
        }
    }

    private static boolean isInteger(Object value) {
        try {
            Long.parseLong(value.toString());
            return true;
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    /** Original {@code RTTYSystem.listen}: returns the channel and queues the fresh ping reply. */
    public static RTTYChannel listen(Level level, String channelName) {
        RTTYChannel channel = peek(level, channelName);
        if (channel != null && channel.signal != null && isPingAllowed() && level != null
                && channel.timeStamp >= level.getGameTime() - 1
                && "ping".equalsIgnoreCase(channel.signal.toString())) {
            broadcast(level, channelName, "pong");
        }
        return channel;
    }

    /** Raw channel lookup without the ping side effect (the old RbmkRtty.listen contract). */
    public static RTTYChannel peek(Level level, String channelName) {
        if (level == null || channelName == null || channelName.isEmpty()) return null;
        synchronized (RTTYSystem.class) {
            Map<String, RTTYChannel> channels = BROADCAST.get(level);
            return channels == null ? null : channels.get(channelName);
        }
    }

    /** Original {@code updateBroadcastQueue}: publish pending channels and refresh the test channel. */
    public static void updateBroadcastQueue(Level level) {
        if (level == null) return;
        publishInternal(level);
    }

    /** Original server-wide call; publishes every loaded server level once. */
    public static void updateBroadcastQueue(MinecraftServer server) {
        if (server == null) return;
        for (net.minecraft.server.level.ServerLevel level : server.getAllLevels()) publishInternal(level);
    }

    /** Convenience for call sites without a server reference (no-op on the client or when absent). */
    public static void updateBroadcastQueue() {
        MinecraftServer server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server != null) updateBroadcastQueue(server);
    }

    private static void publishInternal(Level level) {
        if (level == null || level.isClientSide) return;
        long time = level.getGameTime();
        synchronized (RTTYSystem.class) {
            Map<String, RTTYChannel> channels = BROADCAST.computeIfAbsent(level, key -> new LinkedHashMap<>());
            LinkedHashMap<String, Object> pending = NEW_MESSAGES.get(level);
            List<Map.Entry<String, Object>> published = pending == null || pending.isEmpty()
                    ? List.of() : new ArrayList<>(pending.entrySet());
            for (Map.Entry<String, Object> entry : published) {
                RTTYChannel channel = new RTTYChannel();
                channel.timeStamp = time;
                channel.signal = entry.getValue();
                channels.put(entry.getKey(), channel);
            }
            RTTYChannel test = new RTTYChannel();
            test.timeStamp = time;
            test.signal = getTestSender(time);
            channels.put(TEST_CHANNEL, test);
            if (pending != null) pending.clear();
            LAST_PUBLISH.put(level, time);
            if (!published.isEmpty()) {
                Map<String, List<RTTYSubscription>> subs = SUBSCRIBERS.get(level);
                if (subs != null) {
                    for (Map.Entry<String, Object> entry : published) {
                        List<RTTYSubscription> list = subs.get(entry.getKey());
                        if (list == null || list.isEmpty()) continue;
                        RTTYChannel message = channels.get(entry.getKey());
                        for (RTTYSubscription subscription : new ArrayList<>(list)) {
                            if (subscription.active()) subscription.subscriber().onSignal(level, entry.getKey(), message);
                        }
                    }
                }
            }
        }
    }

    /** Existing {@code RbmkRtty.serverTick}: at most one publish per game tick per level. */
    public static void serverTick(Level level) {
        if (level == null || level.isClientSide) return;
        long now = level.getGameTime();
        synchronized (RTTYSystem.class) {
            Long last = LAST_PUBLISH.get(level);
            if (last != null && last == now) return;
        }
        publishInternal(level);
    }

    /** Existing {@code RbmkRtty.publish}: unconditional publish used by tests and direct tickers. */
    public static void publish(Level level) {
        if (level == null) return;
        publishInternal(level);
    }

    /** Subscribes to publish notifications of one channel on one level; order = subscription order. */
    public static RTTYSubscription subscribe(Level level, String channelName, RTTYSubscriber subscriber) {
        if (level == null || channelName == null || channelName.isEmpty() || subscriber == null) {
            throw new IllegalArgumentException("level, channel and subscriber are required");
        }
        RTTYSubscription subscription = new RTTYSubscription(level, channelName, subscriber);
        synchronized (RTTYSystem.class) {
            SUBSCRIBERS.computeIfAbsent(level, key -> new LinkedHashMap<>())
                    .computeIfAbsent(channelName, key -> new ArrayList<>()).add(subscription);
        }
        return subscription;
    }

    public static boolean unsubscribe(RTTYSubscription subscription) {
        if (subscription == null) return false;
        synchronized (RTTYSystem.class) {
            if (!subscription.active()) return false;
            subscription.deactivate();
            Map<String, List<RTTYSubscription>> subs = SUBSCRIBERS.get(subscription.level());
            if (subs == null) return true;
            List<RTTYSubscription> list = subs.get(subscription.channel());
            if (list != null) {
                list.remove(subscription);
                if (list.isEmpty()) subs.remove(subscription.channel());
            }
            return true;
        }
    }

    public static int subscriberCount(Level level, String channelName) {
        synchronized (RTTYSystem.class) {
            Map<String, List<RTTYSubscription>> subs = SUBSCRIBERS.get(level);
            if (subs == null) return 0;
            List<RTTYSubscription> list = subs.get(channelName);
            return list == null ? 0 : list.size();
        }
    }

    /** Clears every channel, queued signal and subscriber of one level (tests/reloads). */
    public static void clear(Level level) {
        if (level == null) return;
        synchronized (RTTYSystem.class) {
            BROADCAST.remove(level);
            NEW_MESSAGES.remove(level);
            LAST_PUBLISH.remove(level);
            Map<String, List<RTTYSubscription>> subs = SUBSCRIBERS.remove(level);
            if (subs != null) for (List<RTTYSubscription> list : subs.values()) for (RTTYSubscription s : list) s.deactivate();
        }
    }

    /** Snapshot of stored channel names on a level, sorted for deterministic tests/diagnostics. */
    public static List<String> channels(Level level) {
        synchronized (RTTYSystem.class) {
            Map<String, RTTYChannel> channels = BROADCAST.get(level);
            if (channels == null) return List.of();
            List<String> names = new ArrayList<>(channels.keySet());
            Collections.sort(names);
            return names;
        }
    }

    /**
     * Port-extension NBT snapshot: {@code channels} list of {@code {name, timeStamp, type, signal}}.
     * The original in-memory bus had no persistence; this is used for save migration and tests.
     */
    public static CompoundTag saveToNbt(Level level, CompoundTag tag) {
        if (tag == null) tag = new CompoundTag();
        ListTag list = new ListTag();
        synchronized (RTTYSystem.class) {
            Map<String, RTTYChannel> channels = BROADCAST.get(level);
            if (channels != null) for (Map.Entry<String, RTTYChannel> entry : channels.entrySet()) {
                if (TEST_CHANNEL.equals(entry.getKey())) continue;
                RTTYChannel channel = entry.getValue();
                if (channel == null || channel.signal == null) continue;
                CompoundTag entryTag = new CompoundTag();
                entryTag.putString("name", entry.getKey());
                entryTag.putLong("timeStamp", channel.timeStamp);
                entryTag.putString("type", signalType(channel.signal));
                entryTag.putString("signal", channel.signal.toString());
                list.add(entryTag);
            }
        }
        tag.put("channels", list);
        return tag;
    }

    /** Restores a snapshot written by {@link #saveToNbt}, replacing the level's stored channels. */
    public static void loadFromNbt(Level level, CompoundTag tag) {
        if (level == null || tag == null) return;
        synchronized (RTTYSystem.class) {
            Map<String, RTTYChannel> channels = BROADCAST.computeIfAbsent(level, key -> new LinkedHashMap<>());
            channels.clear();
            for (Tag raw : tag.getList("channels", Tag.TAG_COMPOUND)) {
                CompoundTag entry = (CompoundTag) raw;
                String name = entry.getString("name");
                if (name.isEmpty()) continue;
                RTTYChannel channel = new RTTYChannel();
                channel.timeStamp = entry.getLong("timeStamp");
                channel.signal = readSignal(entry.getString("type"), entry.getString("signal"));
                channels.put(name, channel);
            }
        }
    }

    private static String signalType(Object signal) {
        if (signal instanceof String) return "string";
        if (signal instanceof Integer) return "int";
        if (signal instanceof Long) return "long";
        if (signal instanceof Double) return "double";
        if (signal instanceof Float) return "float";
        if (signal instanceof Boolean) return "boolean";
        if (signal instanceof Character) return "char";
        return "string";
    }

    private static Object readSignal(String type, String value) {
        return switch (type) {
            case "int" -> parseInt(value);
            case "long" -> parseLong(value);
            case "double" -> Double.parseDouble(value);
            case "float" -> Float.parseFloat(value);
            case "boolean" -> Boolean.parseBoolean(value);
            case "char" -> value.isEmpty() ? '\0' : value.charAt(0);
            default -> value;
        };
    }

    private static int parseInt(String text) {
        try { return Integer.parseInt(text); } catch (RuntimeException ex) { return 0; }
    }

    private static long parseLong(String text) {
        try { return Long.parseLong(text); } catch (RuntimeException ex) { return 0L; }
    }

    /**
     * Original {@code DimensionManager.getWorld(int)} equivalent for the satellite relay command.
     * 1.20.1 has no numeric dimension registry; the three vanilla legacy ids are mapped and any
     * other id has no loaded world (null), matching an unregistered 1.7.10 dimension.
     */
    public static Level worldByDimensionId(MinecraftServer server, int dimensionId) {
        if (server == null) return null;
        return switch (dimensionId) {
            case 0 -> server.getLevel(Level.OVERWORLD);
            case -1 -> server.getLevel(Level.NETHER);
            case 1 -> server.getLevel(Level.END);
            default -> null;
        };
    }

    /** Song of Storms at 300 BPM, original test transmitter (signal of channel {@value #TEST_CHANNEL}). */
    public static Object getTestSender(long timeStamp) {
        int tempo = 4;
        int time = (int) (timeStamp % (tempo * 160));
        Instrument flute = Instrument.PIANO;
        Instrument accordion = Instrument.BASSGUITAR;

        if (time == tempo * 0) return NoteBuilder.start().add(accordion, Note.C, Octave.LOW).end();
        if (time == tempo * 2) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).add(accordion, Note.F, Octave.LOW).add(accordion, Note.A, Octave.LOW).end();
        if (time == tempo * 4) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).add(accordion, Note.F, Octave.LOW).add(accordion, Note.A, Octave.LOW).end();

        if (time == tempo * 6) return NoteBuilder.start().add(accordion, Note.C, Octave.LOW).end();
        if (time == tempo * 8) return NoteBuilder.start().add(accordion, Note.E, Octave.LOW).add(accordion, Note.G, Octave.LOW).add(accordion, Note.B, Octave.LOW).end();

        if (time == tempo * 12) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).end();
        if (time == tempo * 14) return NoteBuilder.start().add(accordion, Note.F, Octave.LOW).add(accordion, Note.A, Octave.LOW).add(accordion, Note.C, Octave.MID).end();
        if (time == tempo * 16) return NoteBuilder.start().add(accordion, Note.F, Octave.LOW).add(accordion, Note.A, Octave.LOW).add(accordion, Note.C, Octave.MID).end();

        if (time == tempo * 18) return NoteBuilder.start().add(accordion, Note.C, Octave.LOW).end();
        if (time == tempo * 20) return NoteBuilder.start().add(accordion, Note.E, Octave.LOW).add(accordion, Note.G, Octave.LOW).add(accordion, Note.B, Octave.LOW).end();

        if (time == tempo * 24) return NoteBuilder.start().add(accordion, Note.C, Octave.LOW).end();
        if (time == tempo * 26) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).add(accordion, Note.F, Octave.LOW).add(accordion, Note.A, Octave.LOW).end();
        if (time == tempo * 28) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).add(accordion, Note.F, Octave.LOW).add(accordion, Note.A, Octave.LOW).end();

        if (time == tempo * 30) return NoteBuilder.start().add(accordion, Note.C, Octave.LOW).end();
        if (time == tempo * 32) return NoteBuilder.start().add(accordion, Note.E, Octave.LOW).add(accordion, Note.G, Octave.LOW).add(accordion, Note.B, Octave.LOW).end();

        if (time == tempo * 36) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).end();
        if (time == tempo * 38) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).add(accordion, Note.F, Octave.LOW).add(accordion, Note.A, Octave.LOW).end();
        if (time == tempo * 40) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).add(accordion, Note.F, Octave.LOW).add(accordion, Note.A, Octave.LOW).end();

        if (time == tempo * 42) return NoteBuilder.start().add(accordion, Note.C, Octave.LOW).end();
        if (time == tempo * 44) return NoteBuilder.start().add(accordion, Note.E, Octave.LOW).add(accordion, Note.G, Octave.LOW).add(accordion, Note.B, Octave.LOW).end();

        if (time == tempo * 48) return NoteBuilder.start().add(accordion, Note.C, Octave.LOW).add(flute, Note.D, Octave.LOW).end();
        if (time == tempo * 50) return NoteBuilder.start().add(flute, Note.F, Octave.LOW).end();
        if (time == tempo * 52) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).add(accordion, Note.F, Octave.LOW).add(accordion, Note.A, Octave.LOW).add(flute, Note.D, Octave.MID).end();
        if (time == tempo * 54) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).add(accordion, Note.F, Octave.LOW).add(accordion, Note.A, Octave.LOW).end();

        if (time == tempo * 56) return NoteBuilder.start().add(accordion, Note.C, Octave.LOW).add(flute, Note.D, Octave.LOW).end();
        if (time == tempo * 58) return NoteBuilder.start().add(flute, Note.F, Octave.LOW).end();
        if (time == tempo * 60) return NoteBuilder.start().add(accordion, Note.E, Octave.LOW).add(accordion, Note.G, Octave.LOW).add(accordion, Note.B, Octave.LOW).add(flute, Note.D, Octave.MID).end();

        if (time == tempo * 64) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).add(flute, Note.E, Octave.MID).end();
        if (time == tempo * 66) return NoteBuilder.start().add(accordion, Note.F, Octave.LOW).add(accordion, Note.A, Octave.LOW).add(accordion, Note.C, Octave.MID).end();
        if (time == tempo * 67) return NoteBuilder.start().add(flute, Note.F, Octave.MID).end();
        if (time == tempo * 68) return NoteBuilder.start().add(accordion, Note.F, Octave.LOW).add(accordion, Note.A, Octave.LOW).add(accordion, Note.C, Octave.MID).add(flute, Note.E, Octave.MID).end();
        if (time == tempo * 69) return NoteBuilder.start().add(flute, Note.F, Octave.MID).end();

        if (time == tempo * 70) return NoteBuilder.start().add(accordion, Note.C, Octave.LOW).add(flute, Note.E, Octave.MID).end();
        if (time == tempo * 71) return NoteBuilder.start().add(flute, Note.B, Octave.MID).end();
        if (time == tempo * 72) return NoteBuilder.start().add(accordion, Note.E, Octave.LOW).add(accordion, Note.G, Octave.LOW).add(accordion, Note.B, Octave.LOW).add(flute, Note.A, Octave.MID).end();

        if (time == tempo * 76) return NoteBuilder.start().add(accordion, Note.G, Octave.LOW).add(flute, Note.A, Octave.MID).end();
        if (time == tempo * 78) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).add(accordion, Note.F, Octave.LOW).add(accordion, Note.B, Octave.MID).add(flute, Note.D, Octave.LOW).end();
        if (time == tempo * 80) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).add(accordion, Note.F, Octave.LOW).add(accordion, Note.B, Octave.MID).add(flute, Note.F, Octave.LOW).end();
        if (time == tempo * 81) return NoteBuilder.start().add(flute, Note.G, Octave.MID).end();

        if (time == tempo * 82) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).add(flute, Note.A, Octave.MID).end();
        if (time == tempo * 84) return NoteBuilder.start().add(accordion, Note.C, Octave.LOW).add(accordion, Note.F, Octave.LOW).add(accordion, Note.A, Octave.LOW).end();

        if (time == tempo * 88) return NoteBuilder.start().add(accordion, Note.G, Octave.LOW).add(flute, Note.A, Octave.MID).end();
        if (time == tempo * 90) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).add(accordion, Note.F, Octave.LOW).add(accordion, Note.B, Octave.MID).add(flute, Note.D, Octave.LOW).end();
        if (time == tempo * 92) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).add(accordion, Note.F, Octave.LOW).add(accordion, Note.B, Octave.MID).add(flute, Note.F, Octave.LOW).end();
        if (time == tempo * 93) return NoteBuilder.start().add(accordion, Note.B, Octave.MID).add(flute, Note.G, Octave.MID).end();

        if (time == tempo * 94) return NoteBuilder.start().add(accordion, Note.F, Octave.LOW).add(flute, Note.E, Octave.LOW).end();
        if (time == tempo * 96) return NoteBuilder.start().add(accordion, Note.C, Octave.LOW).add(accordion, Note.F, Octave.LOW).add(accordion, Note.A, Octave.LOW).end();

        if (time == tempo * 100) return NoteBuilder.start().add(accordion, Note.C, Octave.LOW).add(flute, Note.D, Octave.LOW).end();
        if (time == tempo * 101) return NoteBuilder.start().add(flute, Note.F, Octave.LOW).end();
        if (time == tempo * 102) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).add(accordion, Note.F, Octave.LOW).add(accordion, Note.B, Octave.MID).add(flute, Note.D, Octave.MID).end();
        if (time == tempo * 104) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).add(accordion, Note.F, Octave.LOW).add(accordion, Note.B, Octave.MID).end();

        if (time == tempo * 106) return NoteBuilder.start().add(accordion, Note.C, Octave.LOW).add(flute, Note.D, Octave.LOW).end();
        if (time == tempo * 107) return NoteBuilder.start().add(flute, Note.F, Octave.LOW).end();
        if (time == tempo * 108) return NoteBuilder.start().add(accordion, Note.E, Octave.LOW).add(accordion, Note.G, Octave.LOW).add(accordion, Note.B, Octave.MID).add(flute, Note.D, Octave.MID).end();

        if (time == tempo * 112) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).add(flute, Note.E, Octave.MID).end();
        if (time == tempo * 114) return NoteBuilder.start().add(accordion, Note.F, Octave.LOW).add(accordion, Note.A, Octave.LOW).add(accordion, Note.C, Octave.MID).end();
        if (time == tempo * 115) return NoteBuilder.start().add(flute, Note.F, Octave.MID).end();
        if (time == tempo * 116) return NoteBuilder.start().add(accordion, Note.F, Octave.LOW).add(accordion, Note.A, Octave.LOW).add(accordion, Note.C, Octave.MID).add(flute, Note.E, Octave.MID).end();
        if (time == tempo * 117) return NoteBuilder.start().add(flute, Note.F, Octave.MID).end();

        if (time == tempo * 118) return NoteBuilder.start().add(accordion, Note.C, Octave.LOW).add(flute, Note.E, Octave.MID).end();
        if (time == tempo * 119) return NoteBuilder.start().add(flute, Note.C, Octave.MID).end();
        if (time == tempo * 120) return NoteBuilder.start().add(accordion, Note.E, Octave.LOW).add(accordion, Note.G, Octave.LOW).add(accordion, Note.B, Octave.MID).add(flute, Note.A, Octave.MID).end();

        if (time == tempo * 124) return NoteBuilder.start().add(accordion, Note.G, Octave.LOW).add(flute, Note.A, Octave.MID).end();
        if (time == tempo * 126) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).add(accordion, Note.F, Octave.LOW).add(accordion, Note.A, Octave.MID).add(flute, Note.D, Octave.LOW).end();
        if (time == tempo * 128) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).add(accordion, Note.F, Octave.LOW).add(accordion, Note.A, Octave.MID).add(flute, Note.F, Octave.LOW).end();
        if (time == tempo * 129) return NoteBuilder.start().add(flute, Note.G, Octave.MID).end();

        if (time == tempo * 130) return NoteBuilder.start().add(accordion, Note.F, Octave.LOW).add(flute, Note.A, Octave.MID).end();
        if (time == tempo * 132) return NoteBuilder.start().add(accordion, Note.C, Octave.LOW).add(accordion, Note.E, Octave.LOW).add(accordion, Note.A, Octave.MID).add(accordion, Note.G, Octave.LOW).end();
        if (time == tempo * 134) return NoteBuilder.start().add(flute, Note.A, Octave.MID).end();

        if (time == tempo * 136) return NoteBuilder.start().add(accordion, Note.C, Octave.LOW).add(flute, Note.D, Octave.LOW).end();
        if (time == tempo * 138) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).add(accordion, Note.F, Octave.LOW).add(accordion, Note.A, Octave.MID).end();
        if (time == tempo * 140) return NoteBuilder.start().add(accordion, Note.D, Octave.LOW).add(accordion, Note.F, Octave.LOW).add(accordion, Note.A, Octave.MID).end();

        return "";
    }
}
