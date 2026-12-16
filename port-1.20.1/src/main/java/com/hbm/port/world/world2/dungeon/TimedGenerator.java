package com.hbm.port.world.world2.dungeon;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.world.generator.TimedGenerator}: a per-dimension FIFO queue of
 * {@link ITimedJob}s. The original {@code ModEventHandler} called
 * {@code TimedGenerator.automaton(world, 100)} on every world tick START; the {@code amount}
 * argument was ignored and the loop ran jobs until the list was empty or ten milliseconds had
 * elapsed. Both are kept: {@link #automaton(Level)} uses the original ten millisecond budget,
 * {@link #automaton(Level, long)} takes an explicit budget for tests, and {@link #drain(Level)}
 * runs the queue to completion.
 *
 * <p>The original keyed the static map by numeric dimension id; 1.20.1 keys by
 * {@link Level#dimension()}.</p>
 */
public final class TimedGenerator {
    /** Original {@code while(start + 10 > System.currentTimeMillis())}. */
    public static final long BUDGET_MILLIS = 10L;

    private static final Map<ResourceKey<Level>, Deque<ITimedJob>> OPERATIONS = new HashMap<>();

    private TimedGenerator() { }

    /** Original {@code automaton(world, amount)} with the original hard-coded 10 ms budget. */
    public static void automaton(Level world) {
        automaton(world, BUDGET_MILLIS);
    }

    /** The original automaton loop with an explicit time budget in milliseconds. */
    public static void automaton(Level world, long budgetMillis) {
        Deque<ITimedJob> list = OPERATIONS.get(world.dimension());
        if (list == null) return;
        long start = System.currentTimeMillis();
        while (start + budgetMillis > System.currentTimeMillis()) {
            ITimedJob entry = list.pollFirst();
            if (entry == null) return;
            entry.work();
        }
    }

    /** Runs every currently queued job for the level in FIFO order (tests and world unload). */
    public static void drain(Level world) {
        Deque<ITimedJob> list = OPERATIONS.get(world.dimension());
        if (list == null) return;
        ITimedJob entry;
        while ((entry = list.pollFirst()) != null) entry.work();
    }

    public static void addOp(Level world, ITimedJob job) {
        OPERATIONS.computeIfAbsent(world.dimension(), key -> new ArrayDeque<>()).addLast(job);
    }

    public static int pending(Level world) {
        Deque<ITimedJob> list = OPERATIONS.get(world.dimension());
        return list == null ? 0 : list.size();
    }

    public static List<ITimedJob> snapshot(Level world) {
        Deque<ITimedJob> list = OPERATIONS.get(world.dimension());
        return list == null ? List.of() : new ArrayList<>(list);
    }

    public static void clear(Level world) {
        OPERATIONS.remove(world.dimension());
    }

    public static void clearAll() {
        OPERATIONS.clear();
    }

    /** Original {@code TimedGenerator.ITimedJob}. */
    public interface ITimedJob {
        void work();
    }
}
