package com.hbm.port.machine.rbmk;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Stage 1 RBMK column simulation for one server level.
 *
 * <p>The original runs the collected neutron streams at the start of the server tick and lets
 * each block entity tick later in the world tick. This port drives all columns from one place:
 * the first RBMK column ticked in a game tick processes the streams emitted during the previous
 * tick and then ticks every registered column once, in position order. That preserves the
 * original one-tick stream latency and makes the simulation deterministic. Game tests call
 * {@link #tickOnce()} directly.</p>
 */
public final class RbmkSimulation {
    private static final Map<ServerLevel, RbmkSimulation> INSTANCES = new WeakHashMap<>();

    private final ServerLevel level;
    private final Set<RbmkColumnEntity> columns = new LinkedHashSet<>();
    private final List<RbmkNeutronStream> streams = new ArrayList<>();
    private long lastGameTime = Long.MIN_VALUE;
    private long tick;

    private RbmkSimulation(ServerLevel level) {
        this.level = level;
    }

    public static RbmkSimulation get(ServerLevel level) {
        return INSTANCES.computeIfAbsent(level, RbmkSimulation::new);
    }

    public void add(RbmkColumnEntity column) {
        this.columns.add(column);
    }

    public void remove(RbmkColumnEntity column) {
        this.columns.remove(column);
    }

    public void enqueue(RbmkNeutronStream stream) {
        if (!this.level.isClientSide) this.streams.add(stream);
    }

    public long getTick() {
        return this.tick;
    }

    /** Test/diagnostic view of the streams waiting for the next step; not part of the original API. */
    public List<RbmkNeutronStream> pendingStreams() {
        return List.copyOf(this.streams);
    }

    /** Called from every column ticker; only the first call in a game tick does work. */
    public void serverTick() {
        long now = this.level.getGameTime();
        if (now == this.lastGameTime) return;
        this.lastGameTime = now;
        this.tickOnce();
    }

    /** One full simulation step: pending streams first, then every column. */
    public void tickOnce() {
        this.lastGameTime = this.level.getGameTime();
        this.tick++;

        List<RbmkNeutronStream> pending = new ArrayList<>(this.streams);
        this.streams.clear();
        for (RbmkNeutronStream stream : pending) stream.run(this.level);

        List<RbmkColumnEntity> snapshot = new ArrayList<>(this.columns);
        snapshot.removeIf(column -> column.isRemoved() || column.getLevel() != this.level);
        this.columns.removeIf(column -> column.isRemoved() || column.getLevel() != this.level);
        snapshot.sort((a, b) -> {
            BlockPos pa = a.getBlockPos();
            BlockPos pb = b.getBlockPos();
            return pa.compareTo(pb);
        });
        for (RbmkColumnEntity column : snapshot) {
            if (!column.isRemoved()) column.tickColumn();
        }
    }
}
