package com.hbm.port.block.signals;

import com.hbm.port.block.signals.SignalsRegistration.Kind;
import com.hbm.port.explosion.EntityProcessorCrossSmooth;
import com.hbm.port.explosion.ExplosionEffectWeapon;
import com.hbm.port.explosion.ExplosionVNT;
import com.hbm.port.explosion.PlayerProcessorStandard;
import com.hbm.port.api.rtty.ComputerPeripheral;
import com.hbm.port.api.rtty.RTTYSystem;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;

public final class RadioEntity extends BlockEntity implements MenuProvider, ComputerPeripheral {
    final Kind kind;
    String channel = "", expression = "", result = "", prev;
    int signal;
    long updated;
    boolean polling, mode, receiving, first = true, forceRelay;
    final String[] mapping = strings(16), channels = strings(8), names = strings(8), previous = strings(8);
    final int[] conditions = new int[16], counts = new int[3];
    final boolean[] force = new boolean[8];
    final SimpleContainer filters = new SimpleContainer(3);
    final String[] modes = strings(3);
    CompoundTag variables = new CompoundTag();

    RadioEntity(BlockPos pos, BlockState state) {
        super(((RadioTorch) state.getBlock()).kind.type.get(), pos, state);
        kind = ((RadioTorch) state.getBlock()).kind;
        polling = kind == Kind.CONTROLLER;
        Arrays.fill(force, kind == Kind.READER);
    }

    // Look-overlay access for com.hbm.port.overlay (original tile.channel/lastState/lastCount).
    public Kind overlayKind() { return kind; }
    public String overlayChannel() { return channel; }
    public int overlaySignal() { return signal; }
    public String overlayChannelAt(int index) { return channels[index]; }
    public String overlayNameAt(int index) { return names[index]; }
    public int overlayCount(int index) { return counts[index]; }

    private static String[] strings(int size) {
        String[] values = new String[size];
        Arrays.fill(values, "");
        return values;
    }

    @Override public void setLevel(Level world) {
        super.setLevel(world);
        if (updated == 0 && (kind == Kind.RECEIVER || kind == Kind.LOGIC)) updated = world.getGameTime();
    }

    @Override public Component getDisplayName() { return getBlockState().getBlock().getName(); }
    @Override public RadioMenu createMenu(int id, Inventory inv, Player player) { return new RadioMenu(id, inv, this); }

    /* ComputerPeripheral: the original OC component names and callbacks of the radio torches. */

    @Override
    public String componentName() {
        return switch (kind) {
            case SENDER, RECEIVER -> "radio_torch";
            case CONTROLLER -> "radio_controller";
            case READER -> "radio_reader";
            default -> null;
        };
    }

    @Override
    public String[] methods() {
        return switch (kind) {
            case SENDER, RECEIVER -> new String[]{"setChannel", "getChannel", "setPolling", "getPolling",
                    "setCustomMap", "getCustomMap", "setCustomMapValues", "getCustomMapValues"};
            case CONTROLLER -> new String[]{"setChannel", "getChannel", "setPolling", "getPolling", "send"};
            case READER -> new String[]{"setChannel", "getChannel", "setName", "getName", "setPolling", "getPolling", "read"};
            default -> new String[0];
        };
    }

    @Override
    public Object[] invoke(String method, Arguments args) throws Exception {
        if (kind == Kind.SENDER || kind == Kind.RECEIVER) {
            switch (method) {
                case "setChannel" -> { channel = args.checkString(0); setChanged(); return new Object[0]; }
                case "getChannel" -> { return new Object[]{channel}; }
                case "setPolling" -> { polling = args.checkBoolean(0); setChanged(); return new Object[0]; }
                case "getPolling" -> { return new Object[]{polling}; }
                case "setCustomMap" -> { mode = args.checkBoolean(0); setChanged(); return new Object[0]; }
                case "getCustomMap" -> { return new Object[]{mode}; }
                case "setCustomMapValues" -> {
                    Map<?, ?> values = args.checkTable(0);
                    for (int i = 1; i <= 16; i++) {
                        Object value = values.containsKey(i) ? values.get(i) : values.get(Integer.toString(i));
                        if (value instanceof String text) mapping[i - 1] = text;
                    }
                    setChanged();
                    return new Object[0];
                }
                case "getCustomMapValues" -> { return new Object[]{mapping.clone()}; }
                default -> { }
            }
        }
        if (kind == Kind.CONTROLLER) {
            switch (method) {
                case "setChannel" -> { setControllerChannel(args.checkString(0)); return new Object[0]; }
                case "getChannel" -> { return new Object[]{channel}; }
                case "setPolling" -> { polling = args.checkBoolean(0); setChanged(); return new Object[0]; }
                case "getPolling" -> { return new Object[]{polling}; }
                case "send" -> {
                    String command = args.checkString(0);
                    if (level != null && channel != null && !channel.isEmpty() && command != null && !command.isEmpty()) {
                        RTTYSystem.broadcast(level, channel, command);
                    }
                    return new Object[0];
                }
                default -> { }
            }
        }
        if (kind == Kind.READER) {
            switch (method) {
                case "setChannel" -> {
                    int index = args.checkInteger(0);
                    if (index >= 0 && index < channels.length) {
                        String next = args.checkString(1);
                        if (!next.equals(channels[index])) { channels[index] = next; force[index] = true; setChanged(); }
                    }
                    return new Object[0];
                }
                case "getChannel" -> {
                    int index = args.checkInteger(0);
                    return index >= 0 && index < channels.length ? new Object[]{channels[index]} : new Object[0];
                }
                case "setName" -> {
                    int index = args.checkInteger(0);
                    if (index >= 0 && index < names.length) {
                        String next = args.checkString(1);
                        if (!next.equals(names[index])) { names[index] = next; force[index] = true; setChanged(); }
                    }
                    return new Object[0];
                }
                case "getName" -> {
                    int index = args.checkInteger(0);
                    return index >= 0 && index < names.length ? new Object[]{names[index]} : new Object[0];
                }
                case "setPolling" -> { polling = args.checkBoolean(0); setChanged(); return new Object[0]; }
                case "getPolling" -> { return new Object[]{polling}; }
                case "read" -> {
                    int index = args.checkInteger(0);
                    return index >= 0 && index < channels.length ? new Object[]{previous[index]} : new Object[0];
                }
                default -> { }
            }
        }
        throw new NoSuchMethodException(method);
    }

    private void setControllerChannel(String next) {
        if (!next.equals(channel)) {
            channel = next;
            prev = null;
            receiving = false;
            setChanged();
        }
    }

    void tick() {
        RTTYSystem.serverTick(level);
        Direction face = getBlockState().getValue(RadioTorch.FACE);
        BlockPos base = worldPosition.relative(face.getOpposite());
        switch (kind) {
            case SENDER -> {
                BlockState state = level.getBlockState(base);
                int power = state.hasAnalogOutputSignal() ? state.getAnalogOutputSignal(level, base) : level.getSignal(base, face);
                if (polling || power != signal) {
                    changeSignal(power);
                    String message = mode ? mapping[power] : Integer.toString(power);
                    if (!channel.isEmpty() && !message.isEmpty()) RTTYSystem.broadcast(level, channel, message);
                }
            }
            case RECEIVER, LOGIC -> receive();
            case RELAY -> relay();
            case READER -> read(RadioEndpoint.reader(level.getBlockEntity(base)));
            case CONTROLLER -> control(RadioEndpoint.controller(level.getBlockEntity(base)));
            case COUNTER -> count(inventory(level.getBlockEntity(base)));
        }
    }

    private void changeSignal(int value) {
        if (value == signal) return;
        signal = value;
        setChanged();
        level.setBlock(worldPosition, getBlockState().setValue(RadioTorch.LIT, signal != 0), 2);
        if (kind != Kind.SENDER) level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
    }

    private boolean destruct(String message) {
        if (!message.equals("selfdestruct")) return false;
        level.destroyBlock(worldPosition, false);
        // Original TileEntityRadioTorchReceiver/Controller: ExplosionVNT(5) with cross-smooth
        // entity damage (50, piercing 5/0.5), player processor and weapon SFX; no blocks.
        ExplosionVNT vnt = new ExplosionVNT(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                worldPosition.getZ() + 0.5, 5, null);
        vnt.setEntityProcessor(new EntityProcessorCrossSmooth(1, 50).setupPiercing(5F, 0.5F));
        vnt.setPlayerProcessor(new PlayerProcessorStandard());
        vnt.setSFX(new ExplosionEffectWeapon(10, 2.5F, 1F));
        vnt.explode();
        return true;
    }

    private RTTYSystem.Channel listen(String name) {
        return RTTYSystem.listen(level, name);
    }

    private void receive() {
        RTTYSystem.Channel incoming = listen(channel);
        if (incoming == null) {
            if (polling) changeSignal(0);
            return;
        }
        if (!polling && (incoming.timeStamp <= updated - 1 || incoming.timeStamp == -1)) return;
        updated = level.getGameTime();
        String msg = incoming.signal.toString();
        if (kind == Kind.RECEIVER && destruct(msg)) return;
        boolean stale = polling && incoming.timeStamp < updated - 1;
        if (kind == Kind.LOGIC) changeSignal(decode(stale ? "0" : msg));
        else changeSignal(stale ? 0 : decode(msg));
    }

    int decode(String msg) {
        if (kind == Kind.RECEIVER && !mode) {
            try { return Mth.clamp(Integer.parseInt(msg), 0, 15); }
            catch (NumberFormatException ignored) { return 0; }
        }
        for (int n = 0; n < 16; n++) {
            int i = mode ? 15 - n : n;
            if (kind == Kind.RECEIVER ? msg.equals(mapping[i]) : !mapping[i].isEmpty() && matches(msg, i)) return i;
        }
        return 0;
    }

    boolean matches(String msg, int i) {
        String other = mapping[i];
        int op = conditions[i];
        if (op > 5) return switch (op) {
            case 7 -> !msg.equals(other);
            case 8 -> msg.contains(other);
            case 9 -> !msg.contains(other);
            default -> msg.equals(other);
        };
        try {
            long a = Long.parseLong(msg), b = Long.parseLong(other);
            return switch (op) {
                case 1 -> a <= b;
                case 2 -> a >= b;
                case 3 -> a > b;
                case 4 -> a == b;
                case 5 -> a != b;
                default -> a < b;
            };
        } catch (NumberFormatException ignored) { return false; }
    }

    void control(RadioEndpoint.Interactive target) {
        RTTYSystem.Channel input = target == null ? null : listen(channel);
        if (input != null && destruct(input.signal.toString())) return;
        boolean active = input != null && input.timeStamp >= level.getGameTime() - 1 && input.timeStamp != -1;
        if (active) {
            String msg = input.signal.toString();
            if (polling || !receiving || !msg.equals(prev)) RadioEndpoint.dispatch(target, msg);
            if (!msg.equals(prev)) {
                prev = msg;
                setChanged();
            }
        }
        if ((!first || active) && active != receiving) {
            receiving = active;
            setChanged();
        }
        first = false;
    }

    void read(RadioEndpoint.Provider target) {
        if (target == null) return;
        for (int i = 0; i < 8; i++) {
            if (channels[i].isEmpty() || names[i].isEmpty()) continue;
            String value = target.provideRORValue("VAL:" + names[i].toLowerCase(Locale.US));
            if (value != null && (polling || force[i] || !value.equals(previous[i]))) {
                RTTYSystem.broadcast(level, channels[i], value);
                previous[i] = value;
                force[i] = false;
                setChanged();
            }
        }
    }

    static IItemHandler inventory(BlockEntity tile) {
        if (tile instanceof Container inv) return new InvWrapper(inv);
        return tile == null ? null : tile.getCapability(ForgeCapabilities.ITEM_HANDLER).orElse(null);
    }

    void filter(int i, ItemStack held, boolean cycle) {
        ItemStack stack = filters.getItem(i);
        if (cycle && !stack.isEmpty()) {
            var tags = stack.getTags().map(t -> t.location().toString()).sorted().toList();
            int next = modes[i].equals("wildcard") ? 0 : tags.indexOf(modes[i]) + 1;
            modes[i] = modes[i].equals("exact") ? "wildcard" : next < tags.size() ? tags.get(next) : "exact";
        } else {
            filters.setItem(i, held.copy());
            modes[i] = held.isEmpty() ? "" : "wildcard";
        }
        force[i] = true;
        setChanged();
    }

    private boolean accepts(int i, ItemStack item) {
        ItemStack pattern = filters.getItem(i);
        return switch (modes[i]) {
            case "wildcard" -> item.is(pattern.getItem());
            case "", "exact" -> item.is(pattern.getItem()) && item.getDamageValue() == pattern.getDamageValue();
            default -> item.getTags().anyMatch(tag -> modes[i].equals(tag.location().toString()));
        };
    }

    private void count(IItemHandler source) {
        if (source == null) return;
        for (int i = 0; i < 3; i++) {
            if (channels[i].isEmpty() || filters.getItem(i).isEmpty()) continue;
            int total = 0;
            for (int j = 0; j < source.getSlots(); j++) {
                ItemStack item = source.getStackInSlot(j);
                if (!item.isEmpty() && accepts(i, item)) total += item.getCount();
            }
            if (polling || force[i] || total != counts[i]) {
                RTTYSystem.broadcast(level, channels[i], total);
                force[i] = false;
                counts[i] = total;
                setChanged();
            }
        }
    }

    // Odd segments between paired '$' delimiters are channel names. Ignore an unterminated name.
    String expand(boolean initialize) {
        String[] parts = expression.split("\\$", -1);
        StringBuilder text = new StringBuilder(parts[0]);
        for (int i = 1; i + 1 < parts.length; i += 2) {
            if (initialize) variables.putString(parts[i], "");
            String value = variables.getString(parts[i]);
            text.append(value.isEmpty() ? "0" : value).append(parts[i + 1]);
        }
        return text.toString();
    }

    private void relay() {
        if (expression.isEmpty() || channel.isEmpty()) return;
        boolean send = false;
        for (String key : variables.getAllKeys()) {
            RTTYSystem.Channel input = listen(key);
            if (input == null) continue;
            String value = input.signal.toString();
            if (polling || forceRelay || !variables.getString(key).equals(value)) {
                variables.putString(key, polling && input.timeStamp < level.getGameTime() - 1 ? "0" : value);
                send = true;
            }
        }
        if (!send) return;
        try {
            String text = expand(false);
            result = mode ? text : Double.toString(Calculator.evaluateExpression(text));
        } catch (RuntimeException ignored) { result = "0"; }
        RTTYSystem.broadcast(level, channel, result);
        setChanged();
    }

    void configure(CompoundTag data) {
        if (data.contains("p")) polling = data.getBoolean("p");
        if (data.contains("c") && !channel.equals(data.getString("c"))) {
            channel = data.getString("c");
            prev = null;
            receiving = false;
            forceRelay = true;
        }
        String flag = kind == Kind.LOGIC ? "d" : "m";
        if (data.contains(flag)) {
            mode = data.getBoolean(flag);
            if (!mode) forceRelay = true; // Original setConcat assigns before testing and never clears forceUpdate.
        }
        if (kind == Kind.RELAY && data.contains("e") && !expression.equals(data.getString("e"))) {
            expression = data.getString("e");
            variables = new CompoundTag();
            expand(true);
            forceRelay = true;
        }
        if (kind == Kind.READER || kind == Kind.COUNTER) {
            for (int i = 0; i < (kind == Kind.READER ? 8 : 3); i++) {
                if (data.contains("c" + i) && !channels[i].equals(data.getString("c" + i))) {
                    channels[i] = data.getString("c" + i);
                    force[i] = true;
                }
                if (data.contains("n" + i) && !names[i].equals(data.getString("n" + i))) {
                    names[i] = data.getString("n" + i);
                    force[i] = true;
                }
            }
        } else for (int i = 0; i < 16; i++) {
            if (data.contains("m" + i)) mapping[i] = data.getString("m" + i);
            if (kind == Kind.LOGIC && data.contains("c" + i)) conditions[i] = Mth.clamp(data.getInt("c" + i), 0, 9);
        }
        setChanged();
    }

    @Override protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        t.putBoolean("p", polling);
        if (kind != Kind.COUNTER && kind != Kind.READER) t.putString("c", channel);
        switch (kind) {
            case SENDER, RECEIVER, LOGIC -> {
                t.putBoolean(kind == Kind.LOGIC ? "d" : "m", mode);
                t.putInt("l", signal);
                t.putLong("u", updated);
                for (int i = 0; i < 16; i++) {
                    if (kind != Kind.LOGIC || !mapping[i].isEmpty()) t.putString("m" + i, mapping[i]);
                    if (conditions[i] > 0) t.putInt("c" + i, conditions[i]);
                }
            }
            case CONTROLLER -> {
                if (prev != null) t.putString("prev", prev);
                t.putBoolean("r", receiving);
            }
            case READER -> {
                for (int i = 0; i < 8; i++) {
                    t.putString("c" + i, channels[i]);
                    t.putString("n" + i, names[i]);
                    t.putString("p" + i, previous[i]);
                }
            }
            case RELAY -> {
                t.putBoolean("m", mode);
                t.putString("e", expression);
                t.putString("l", result);
                t.put("v", variables.copy());
            }
            case COUNTER -> {
                ListTag items = new ListTag();
                for (int i = 0; i < 3; i++) {
                    t.putString("c" + i, channels[i]);
                    t.putInt("l" + i, counts[i]);
                    if (!modes[i].isEmpty()) t.putString("mode" + i, modes[i]);
                    if (filters.getItem(i).isEmpty()) continue;
                    CompoundTag item = filters.getItem(i).save(new CompoundTag());
                    item.putByte("slot", (byte) i);
                    items.add(item);
                }
                t.put("items", items);
            }
        }
    }

    @Override public void load(CompoundTag t) {
        super.load(t);
        polling = t.getBoolean("p");
        channel = t.getString("c");
        mode = t.getBoolean(kind == Kind.LOGIC ? "d" : "m");
        switch (kind) {
            case SENDER, RECEIVER, LOGIC -> {
                signal = t.getInt("l");
                updated = t.getLong("u");
                for (int i = 0; i < 16; i++) {
                    mapping[i] = t.getString("m" + i);
                    conditions[i] = t.getInt("c" + i);
                }
            }
            case CONTROLLER -> {
                prev = t.getString("prev");
                receiving = t.contains("r") ? t.getBoolean("r") : !prev.isEmpty();
                first = true;
            }
            case READER -> {
                for (int i = 0; i < 8; i++) {
                    channels[i] = t.getString("c" + i);
                    names[i] = t.getString("n" + i);
                    previous[i] = t.getString("p" + i);
                    force[i] = true;
                }
            }
            case RELAY -> {
                expression = t.getString("e");
                result = t.getString("l");
                variables = t.getCompound("v").copy();
                forceRelay = false;
            }
            case COUNTER -> {
                for (int i = 0; i < 3; i++) {
                    channels[i] = t.getString("c" + i);
                    counts[i] = t.getInt("l" + i);
                    modes[i] = t.getString("mode" + i);
                }
                filters.clearContent();
                for (Tag item : t.getList("items", Tag.TAG_COMPOUND)) {
                    CompoundTag entry = (CompoundTag) item;
                    int i = entry.getByte("slot");
                    if (i >= 0 && i < 3) filters.setItem(i, ItemStack.of(entry));
                }
            }
        }
    }
}
