package com.hbm.port.machine.fusion;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Slice-local port of {@code com.hbm.uninos.UniNodespace} for the two fusion network providers,
 * {@code KlystronNetworkProvider} and {@code PlasmaNetworkProvider}.
 *
 * <p>The original node spaces are populated by the machines themselves: the torus creates a node
 * on each horizontal side at {@code core + dir * 7, y + 2} with an outward connection one block
 * further, the klystron creates (or adopts) the node four blocks behind its core, and every other
 * fusion device creates its own nodes. A node is identified by dimension, kind and position, so a
 * klystron backed against a torus port adopts the torus's klystron node instead of creating a
 * second one - that shared node is the whole klystron connection, there are no klystron cables.</p>
 *
 * <p>Nodes of the same kind connect when one node's connection points at the other node's
 * position and the other offers the opposite direction, exactly like the port's energy
 * {@code UniNodespace}. Provider and receiver subscriptions are per node and are pruned when the
 * owning block entity is removed or unloaded. Everything is server-side.</p>
 */
public final class FusionNodes {
    public enum Kind { KLYSTRON, PLASMA }

    public static final class Node {
        public final BlockPos pos;
        public final Kind kind;
        public final Set<Direction> connections = new LinkedHashSet<>();
        final Set<Object> providers = new LinkedHashSet<>();
        final Set<Object> receivers = new LinkedHashSet<>();

        Node(BlockPos pos, Kind kind) {
            this.pos = pos;
            this.kind = kind;
        }
    }

    private static final Map<ResourceKey<Level>, Map<Long, Node>> WORLDS = new ConcurrentHashMap<>();

    private FusionNodes() { }

    /// NODE ACCESS ///

    public static Node get(ServerLevel level, Kind kind, BlockPos pos) {
        Map<Long, Node> world = WORLDS.get(level.dimension());
        return world == null ? null : world.get(key(kind, pos));
    }

    /** The original {@code UniNodespace.getNode} plus {@code createNode}: adopts or creates. */
    public static Node getOrCreate(ServerLevel level, Kind kind, BlockPos pos, Direction... connections) {
        Map<Long, Node> world = WORLDS.computeIfAbsent(level.dimension(), key -> new ConcurrentHashMap<>());
        Node node = world.computeIfAbsent(key(kind, pos), key -> new Node(pos.immutable(), kind));
        Collections.addAll(node.connections, connections);
        return node;
    }

    public static void addProvider(ServerLevel level, Kind kind, BlockPos pos, Object provider) {
        getOrCreate(level, kind, pos).providers.add(provider);
    }

    public static void addReceiver(ServerLevel level, Kind kind, BlockPos pos, Object receiver) {
        getOrCreate(level, kind, pos).receivers.add(receiver);
    }

    /** {@code UniNodespace.destroyNode}: forget the node and its subscriptions. */
    public static void remove(ServerLevel level, Kind kind, BlockPos pos) {
        Map<Long, Node> world = WORLDS.get(level.dimension());
        if (world != null) world.remove(key(kind, pos));
    }

    /// NETWORK QUERIES ///

    /** Every receiver of the net that contains the node at {@code pos}, in subscription order. */
    public static List<Object> receivers(ServerLevel level, Kind kind, BlockPos pos) {
        List<Object> out = new ArrayList<>();
        for (Node node : net(level, kind, pos)) {
            node.receivers.removeIf(member -> !isAlive(member));
            out.addAll(node.receivers);
        }
        return out;
    }

    /** Every provider of the net that contains the node at {@code pos}, in subscription order. */
    public static List<Object> providers(ServerLevel level, Kind kind, BlockPos pos) {
        List<Object> out = new ArrayList<>();
        for (Node node : net(level, kind, pos)) {
            node.providers.removeIf(member -> !isAlive(member));
            out.addAll(node.providers);
        }
        return out;
    }

    private static List<Node> net(ServerLevel level, Kind kind, BlockPos pos) {
        Node start = get(level, kind, pos);
        if (start == null) return Collections.emptyList();
        List<Node> out = new ArrayList<>();
        Set<Node> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        Deque<Node> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty()) {
            Node node = queue.poll();
            out.add(node);
            for (Direction dir : node.connections) {
                Node neighbour = get(level, kind, node.pos.relative(dir));
                if (neighbour == null || seen.contains(neighbour)) continue;
                if (!neighbour.connections.contains(dir.getOpposite())) continue;
                seen.add(neighbour);
                queue.add(neighbour);
            }
        }
        return out;
    }

    /** A subscription is dead when its block entity was removed by the chunk or by the player. */
    private static boolean isAlive(Object member) {
        if (member instanceof BlockEntity blockEntity) return !blockEntity.isRemoved();
        return true;
    }

    /** Wipes every node and subscription; used on server stop and by the game tests. */
    public static void clearAll() {
        for (Map<Long, Node> world : WORLDS.values()) {
            for (Node node : world.values()) {
                node.providers.clear();
                node.receivers.clear();
            }
        }
        WORLDS.clear();
    }

    private static long key(Kind kind, BlockPos pos) {
        return pos.asLong() * 2L + (kind == Kind.PLASMA ? 1L : 0L);
    }
}
