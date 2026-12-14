package com.hbm.port.energy.wiring;

import com.hbm.port.api.energy.IEnergyHandler;
import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority;
import com.hbm.port.energy.PowerNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

final class Separator {
    static final long MAX_LIMIT = 10_000_000_000L;
    private final WiringEntity owner;
    final Input input = new Input();
    final Output output = new Output();
    private final long[] history = new long[20];
    private long tracker;
    long second;
    long power;
    long configured = 1_000;
    long actual = configured;
    boolean redstone;
    ConnectionPriority priority = ConnectionPriority.NORMAL;

    Separator(WiringEntity owner) { this.owner = owner; }
    Direction outputDirection() { return owner.facing().getClockWise(); }
    long lastTick() { return history[19]; }

    void configure(long limit, ConnectionPriority priority) {
        configured = Math.max(0, Math.min(MAX_LIMIT, limit));
        this.priority = priority;
        owner.sync();
    }

    void tick(ServerLevel level, PowerNode outgoing) {
        long previous = actual;
        actual = configured;
        if (outgoing.hasValidNet()) {
            long demand = 0;
            for (IEnergyReceiver receiver : outgoing.net.receivers()) {
                demand += receiver instanceof Input ? receiver.getMaxPower()
                        : Math.min(receiver.getMaxPower() - receiver.getPower(), receiver.getReceiverSpeed());
            }
            actual = Math.min(demand, configured);
        }
        actual = Math.max(power, actual);
        if (previous != actual) owner.setChanged();
        long total = 0;
        for (long amount : history) total += amount;
        boolean changed = total != second || tracker != lastTick();
        System.arraycopy(history, 1, history, 0, 19);
        history[19] = tracker;
        tracker = 0;
        second = total;
        BlockPos pos = owner.getBlockPos();
        Direction dir = outputDirection();
        boolean disabled = level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.relative(dir))
                || level.hasNeighborSignal(pos.relative(dir.getOpposite()));
        if (changed || redstone != disabled) {
            redstone = disabled;
            owner.sync();
        }
    }

    abstract class Port implements IEnergyHandler {
        @Override public long getMaxPower() { return actual; }
        @Override public long getPower() { return power; }
        @Override public void setPower(long value) { power = value; owner.setChanged(); }
        @Override public boolean isLoaded() { return !owner.isRemoved() && owner.hasLevel(); }
    }

    final class Input extends Port implements IEnergyReceiver {
        @Override public boolean canConnect(Direction side) { return side == outputDirection().getOpposite(); }
        @Override public long getReceiverSpeed() { return redstone || configured < actual ? 0 : actual; }
        @Override public ConnectionPriority getPriority() { return priority; }
    }

    final class Output extends Port implements IEnergyProvider {
        @Override public boolean canConnect(Direction side) { return side == outputDirection(); }
        @Override public long getProviderSpeed() { return redstone ? 0 : actual; }
        @Override public void usePower(long amount) { setPower(power - amount); tracker += amount; }
    }

    void save(CompoundTag tag) {
        tag.putLong("power", power);
        tag.putLong("configuredLimit", configured);
        tag.putLong("actualLimit", actual);
        tag.putByte("p", (byte) priority.ordinal());
    }

    void load(CompoundTag tag) {
        power = tag.getLong("power");
        configured = tag.getLong("configuredLimit");
        actual = tag.getLong("actualLimit");
        int p = tag.getByte("p");
        if (p >= 0 && p < ConnectionPriority.values().length) priority = ConnectionPriority.values()[p];
        redstone = tag.getBoolean("redstone");
        history[19] = tag.getLong("tick");
        second = tag.getLong("second");
    }
}
