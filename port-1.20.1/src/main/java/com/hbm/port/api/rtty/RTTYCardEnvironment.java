package com.hbm.port.api.rtty;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;

/**
 * Port of the original {@code ItemRTTYCard.Environment} and {@code RTTYChanHandle}. The original
 * classes are OpenComputers {@code ManagedEnvironment}/{@code AbstractValue} objects; this
 * standalone version keeps the same callbacks, NBT keys, buffering rules and update loop without
 * referencing {@code li.cil.oc}, and implements the port's {@link ComputerPeripheral} surface so
 * a future optional OC bridge can delegate to it.
 *
 * <p>Original semantics kept: bound events start with timestamp {@code -1}; {@link #update()}
 * listens on each bound channel through {@link RTTYSystem#listen} (so ping/pong applies), skips
 * channels whose timestamp did not advance, stores the channel timestamp and emits
 * {@code computer.signal(channel, signal)}; the tag key is {@code boundEvents} and is only
 * written while at least one event is bound. Handle NBT keys are {@code cardAddress} and
 * {@code channel}. {@code readSync}/{@code writeSync} executed immediately here because the port
 * has no OC machine scheduler; the OC-only one-tick callback delay is documented in NOTES.</p>
 */
public final class RTTYCardEnvironment implements ComputerPeripheral {
    public static final String NBT_BOUND_EVENTS = "boundEvents";

    private final Level world;
    private final String address;
    private final LinkedHashMap<String, Long> boundEvents = new LinkedHashMap<>();
    private BiConsumer<String, Object> signalSink;

    public RTTYCardEnvironment(Level world, String address) {
        if (world == null) throw new IllegalArgumentException("world is required");
        if (address == null || address.isEmpty()) throw new IllegalArgumentException("address is required");
        this.world = world;
        this.address = address;
    }

    public Level world() { return this.world; }
    public String address() { return this.address; }

    /** Test/CC bridge hook replacing OC's {@code node().sendToReachable("computer.signal", channel, signal)}. */
    public void setSignalSink(BiConsumer<String, Object> signalSink) { this.signalSink = signalSink; }

    protected void emitSignal(String channel, Object signal) {
        if (this.signalSink != null) this.signalSink.accept(channel, signal);
    }

    public Map<String, Long> boundEvents() { return Map.copyOf(this.boundEvents); }
    public boolean hasBoundEvents() { return !this.boundEvents.isEmpty(); }

    public Handle open(String channel) {
        return new Handle(this.world, parseChannel(channel), this.address);
    }

    public void bindEvent(String channel) {
        String name = parseChannel(channel);
        this.boundEvents.put(name, -1L);
    }

    public void unbindEvent(String channel) {
        this.boundEvents.remove(parseChannel(channel));
    }

    /** Original {@code Environment.update}: runs once per host tick while events are bound. */
    public void update() {
        if (this.boundEvents.isEmpty()) return;
        for (Map.Entry<String, Long> event : new ArrayList<>(this.boundEvents.entrySet())) {
            RTTYSystem.RTTYChannel chan = RTTYSystem.listen(this.world, event.getKey());
            if (chan == null) continue;
            long last = event.getValue() == null ? -1L : event.getValue();
            if (chan.timeStamp <= last) continue;
            this.boundEvents.put(event.getKey(), chan.timeStamp);
            emitSignal(event.getKey(), chan.signal);
        }
    }

    public void save(CompoundTag nbt) {
        if (this.boundEvents.isEmpty()) return;
        ListTag events = new ListTag();
        for (String event : this.boundEvents.keySet()) events.add(StringTag.valueOf(event));
        nbt.put(NBT_BOUND_EVENTS, events);
    }

    public void load(CompoundTag nbt) {
        if (!nbt.contains(NBT_BOUND_EVENTS, Tag.TAG_LIST)) return;
        ListTag events = nbt.getList(NBT_BOUND_EVENTS, Tag.TAG_STRING);
        for (int i = 0; i < events.size(); i++) {
            String event = events.getString(i);
            if (!event.isEmpty()) this.boundEvents.put(event, -1L);
        }
    }

    private static String parseChannel(String channel) {
        if (channel == null || channel.isEmpty()) {
            throw new IllegalArgumentException("bad argument #1 (channel name expected, got no value)");
        }
        return channel;
    }

    /* ComputerPeripheral: exact original OC component name/callback list. */
    @Override public String componentName() { return "rtty"; }

    @Override public String[] methods() { return new String[]{"open", "bindEvent", "unbindEvent"}; }

    @Override
    public Object[] invoke(String method, Arguments args) throws Exception {
        return switch (method) {
            case "open" -> new Object[]{open(args.checkString(0))};
            case "bindEvent" -> { bindEvent(args.checkString(0)); yield new Object[0]; }
            case "unbindEvent" -> { unbindEvent(args.checkString(0)); yield new Object[0]; }
            default -> throw new NoSuchMethodException(method);
        };
    }

    /** Port of {@code ItemRTTYCard.RTTYChanHandle}. */
    public static final class Handle implements ComputerPeripheral {
        public static final String NBT_ADDRESS = "cardAddress";
        public static final String NBT_CHANNEL = "channel";

        private final Level world;
        private String cardAddress;
        private String channel;
        private long lastRead = -1L;

        /** Required for deserialization like the original no-arg constructor. */
        public Handle() {
            this.world = null;
            this.cardAddress = "";
            this.channel = "";
        }

        public Handle(Level world, String channel, String cardAddress) {
            this.world = world;
            this.channel = channel;
            this.cardAddress = cardAddress;
        }

        public String address() { return this.cardAddress; }
        public Handle bind(Level world) { return new Handle(world, this.channel, this.cardAddress); }
        Level world() { return this.world; }

        public String channel() { return this.channel; }

        public Object[] read() {
            RTTYSystem.RTTYChannel chan = RTTYSystem.listen(this.world, this.channel);
            if (chan == null) return new Object[]{null, false};
            boolean isNew = chan.timeStamp > this.lastRead;
            this.lastRead = chan.timeStamp;
            return new Object[]{chan.signal, isNew};
        }

        public void write(Object signal) {
            RTTYSystem.broadcast(this.world, this.channel, signal);
        }

        /* readSync/writeSync execute immediately in this port (no OC tick scheduler). */
        public Object[] readSync() { return read(); }
        public void writeSync(Object signal) { write(signal); }

        public void save(CompoundTag nbt) {
            nbt.putString(NBT_ADDRESS, this.cardAddress);
            nbt.putString(NBT_CHANNEL, this.channel);
        }

        public void load(CompoundTag nbt) {
            this.cardAddress = nbt.getString(NBT_ADDRESS);
            this.channel = nbt.getString(NBT_CHANNEL);
        }

        @Override public String componentName() { return "rtty_channel"; }

        @Override public String[] methods() {
            return new String[]{"channel", "readSync", "writeSync", "read", "write"};
        }

        @Override
        public Object[] invoke(String method, Arguments args) throws Exception {
            return switch (method) {
                case "channel" -> new Object[]{this.channel};
                case "read", "readSync" -> read();
                case "write", "writeSync" -> {
                    Object signal = args.isString(0) ? args.checkString(0) : args.checkAny(0);
                    write(signal);
                    yield new Object[0];
                }
                default -> throw new NoSuchMethodException(method);
            };
        }
    }
}
