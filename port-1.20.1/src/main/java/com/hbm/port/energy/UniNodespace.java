package com.hbm.port.energy;

import com.hbm.port.api.energy.IEnergyHandler;
import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.tile.IPortManaged;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of {@code com.hbm.uninos.UniNodespace} for power nodes only.
 *
 * <p>Nodespace is an invisible dimension where nodes exist; a node is the "soul" of a tile entity
 * with networking capabilities. Nodes connect to each other by position, independent of whether
 * the owning chunk is loaded, and their nets are rebuilt on the next nodespace pass whenever the
 * topology changes. All state is keyed by dimension, so nodes of different levels never mix.</p>
 *
 * <p>All mutating entry points are meant to be called from the server thread only: the nodespace
 * is driven from {@code ServerTickEvent.Start} (before machine ticks, like the original
 * {@code ModEventHandler}) and from server-side block entity ticks. Nothing here is touched by
 * packets or by the client.</p>
 *
 * <p>The original subscribes machines to a net through {@code TilePort} /
 * {@code TileEntityProxyCombo} port nodes; that proxy layer is not ported yet, so
 * {@link #refreshHandlers(ServerLevel, PowerNet)} scans the six neighbours of every node of a net
 * instead and subscribes adjacent {@link IEnergyProvider}/{@link IEnergyReceiver} block entities
 * directly. Subscription bookkeeping lives in {@link NetRecord} and mirrors the original
 * {@code NodeNet#links}, {@code #providerEntries} and {@code #receiverEntries}.</p>
 */
public final class UniNodespace {
    /** How often (in ticks) every net of a dimension re-scans its neighbours for new machines. */
    public static final int HANDLER_REFRESH_INTERVAL = 20;
    /** The original reaps expired links and empty networks every 5 minutes. */
    public static final int NET_REAP_INTERVAL = 5 * 60 * 20;

    private static final Map<ResourceKey<Level>, NodeWorld> WORLDS = new HashMap<>();
    private static final Map<PowerNet, NetRecord> NETS = new IdentityHashMap<>();
    private static int reapTimer = NET_REAP_INTERVAL;

    private UniNodespace() { }

    /** Everything {@code NodeNet} kept besides the transfer algorithm itself. */
    static final class NetRecord {
        final ResourceKey<Level> dimension;
        final Set<PowerNode> links = new LinkedHashSet<>();
        final Set<IEnergyProvider> providers = new LinkedHashSet<>();
        final Set<IEnergyReceiver> receivers = new LinkedHashSet<>();

        NetRecord(ResourceKey<Level> dimension) {
            this.dimension = dimension;
        }
    }

    /// NODE ACCESS ///

    public static PowerNode getNode(ServerLevel level, BlockPos pos) {
        return getNode(level.dimension(), pos);
    }

    public static PowerNode getNode(ResourceKey<Level> dimension, BlockPos pos) {
        NodeWorld world = WORLDS.get(dimension);
        return world == null ? null : world.nodes.get(pos);
    }

    public static void createNode(ServerLevel level, PowerNode node) {
        createNode(level.dimension(), node);
    }

    public static void createNode(ResourceKey<Level> dimension, PowerNode node) {
        node.expired = false;
        world(dimension).pushNode(node);
    }

    public static void destroyNode(ServerLevel level, PowerNode node) {
        if (node == null) return;
        destroyNode(level.dimension(), node);
    }

    public static void destroyNode(ResourceKey<Level> dimension, PowerNode node) {
        if (node == null) return;
        NodeWorld world = WORLDS.get(dimension);
        if (world == null) return;
        popNode(world, node);
    }

    /** {@code UniNodespace.destroyNode(world, x, y, z, provider)}, used when only the position is known. */
    public static void destroyNode(ServerLevel level, BlockPos pos) {
        PowerNode node = getNode(level, pos);
        if (node != null) destroyNode(level, node);
    }

    /** {@code UniNodeWorld.popNode}: destroys the node's whole net, which the remaining nodes rebuild. */
    private static void popNode(NodeWorld world, PowerNode node) {
        if (node.expired) return;
        PowerNet net = node.net;
        world.popNode(node);
        node.expired = true;
        if (net != null) destroyNet(net);
        node.net = null;
    }

    /// SERVER TICK ///

    /** {@code UniNodespace.updateNodespace()}: all dimensions in one pass, then the nets. */
    public static void updateNodespace(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) tickLevel(level);
        updateNetworks();
        updateReapTimer();
    }

    /**
     * Deterministic entry point for a single dimension: one nodespace pass plus the net updates,
     * i.e. exactly what one server tick does for that level. Used by the game tests so they do
     * not depend on {@code ServerTickEvent}.
     */
    public static void tick(ServerLevel level) {
        tickLevel(level);
        updateNetworks();
        updateReapTimer();
    }

    private static void tickLevel(ServerLevel level) {
        NodeWorld world = WORLDS.get(level.dimension());
        if (world == null) return;

        // Snapshot because connection checks may create/destroy nets, never nodes of this world.
        for (PowerNode node : new ArrayList<>(world.nodes.values())) {
            if (node.expired) continue;
            if (!node.hasValidNet() || node.recentlyChanged) {
                checkNodeConnection(level, node);
                node.recentlyChanged = false;
            }
        }

        world.ticks++;
        if (world.ticks % HANDLER_REFRESH_INTERVAL == 0) refreshLevelHandlers(level);
    }

    /** {@code NodeNet.resetTrackers()} then {@code NodeNet.update()} for every active net. */
    public static void updateNetworks() {
        for (PowerNet net : NETS.keySet()) net.resetTrackers();
        for (PowerNet net : NETS.keySet()) net.update();

        if (reapTimer <= 0) {
            reapTimer = NET_REAP_INTERVAL;
            for (Map.Entry<PowerNet, NetRecord> entry : new ArrayList<>(NETS.entrySet())) {
                NetRecord record = entry.getValue();
                record.links.removeIf(node -> node.expired);
                if (record.links.isEmpty()) destroyNet(entry.getKey());
            }
        }
    }

    private static void updateReapTimer() {
        if (reapTimer <= 0) reapTimer = NET_REAP_INTERVAL;
        else reapTimer--;
    }

    /// CONNECTIONS ///

    /**
     * {@code UniNodespace.checkNodeConnection}: walk the connection points of the node, look for
     * neighbour nodes and join their nets. Nodes that are left without a valid net afterwards get
     * a fresh one so they can re-check their neighbours on the following pass.
     */
    private static void checkNodeConnection(ServerLevel level, PowerNode node) {
        for (BlockPos target : node.wireLinks) {
            PowerNode other = getNode(level, target);
            if (other != null && other.wireLinks.contains(node.pos)) connectToNode(level, node, other);
        }
        for (Direction dir : node.connections) {
            BlockPos target = node.pos.relative(dir);
            PowerNode neighbour = getNode(level, target);
            if (neighbour == null) continue;
            if (neighbour.hasValidNet() && neighbour.net == node.net) continue;
            if (checkConnection(neighbour, target, dir)) connectToNode(level, node, neighbour);
        }

        if (!node.hasValidNet()) joinLink(level, createNet(level.dimension()), node);
    }

    /**
     * {@code UniNodespace.checkConnection} with {@code skipSideCheck == false}: the other node must
     * occupy the targeted position and offer the opposite direction. This mutual check is what
     * stops cables from linking through a third block.
     */
    public static boolean checkConnection(PowerNode connectsTo, BlockPos targetPos, Direction connectFromDir) {
        if (!connectsTo.pos.equals(targetPos)) return false;
        Direction reverse = connectFromDir.getOpposite();
        for (Direction dir : connectsTo.connections) if (dir == reverse) return true;
        return false;
    }

    /** {@code UniNodespace.connectToNode}: links two nodes, joining their nets when both have one. */
    private static void connectToNode(ServerLevel level, PowerNode origin, PowerNode connection) {
        boolean originValid = origin.hasValidNet();
        boolean connectionValid = connection.hasValidNet();

        if (originValid && connectionValid) {
            if (netNodeCount(origin.net) > netNodeCount(connection.net)) joinNetworks(level, origin.net, connection.net);
            else joinNetworks(level, connection.net, origin.net);
        } else if (!originValid && connectionValid) {
            joinLink(level, connection.net, origin);
        } else if (originValid) {
            joinLink(level, origin.net, connection);
        }
    }

    /** {@code NodeNet.joinLink}: moves the node into the net (leaving its previous one, if any). */
    private static void joinLink(ServerLevel level, PowerNet net, PowerNode node) {
        if (node.net != null && node.net != net) leaveLink(node.net, node);
        links(net).add(node);
        node.setNet(net);
        refreshHandlers(level, net);
    }

    /** {@code NodeNet.leaveLink}. */
    private static void leaveLink(PowerNet net, PowerNode node) {
        links(net).remove(node);
        if (node.net == net) node.setNet(null);
    }

    /** {@code NodeNet.joinNetworks}: folds {@code other} into {@code target} and destroys it. */
    private static void joinNetworks(ServerLevel level, PowerNet target, PowerNet other) {
        if (target == other) return;
        NetRecord targetRecord = NETS.get(target);
        NetRecord otherRecord = NETS.get(other);
        if (targetRecord == null || otherRecord == null) return;

        for (PowerNode node : new ArrayList<>(otherRecord.links)) {
            targetRecord.links.add(node);
            node.setNet(target);
        }
        otherRecord.links.clear();

        // The target's rebuild re-derives the union of both handler sets from the merged topology.
        for (IEnergyProvider provider : otherRecord.providers) other.removeProvider(provider);
        for (IEnergyReceiver receiver : otherRecord.receivers) other.removeReceiver(receiver);
        NETS.remove(other);
        refreshHandlers(level, target);
    }

    /** {@code NodeNet.destroy()}: invalidates the net and detaches every link. */
    private static void destroyNet(PowerNet net) {
        NetRecord record = NETS.remove(net);
        if (record == null) return;
        for (PowerNode node : new ArrayList<>(record.links)) if (node.net == net) node.setNet(null);
        record.links.clear();
        for (IEnergyProvider provider : record.providers) net.removeProvider(provider);
        for (IEnergyReceiver receiver : record.receivers) net.removeReceiver(receiver);
        record.providers.clear();
        record.receivers.clear();
    }

    /// NETS ///

    private static PowerNet createNet(ResourceKey<Level> dimension) {
        PowerNet net = new PowerNet();
        NETS.put(net, new NetRecord(dimension));
        return net;
    }

    public static boolean isActiveNet(PowerNet net) {
        return net != null && NETS.containsKey(net);
    }

    /** The number of cable nodes currently linked into this network. */
    public static int linkCount(PowerNet net) {
        NetRecord record = net == null ? null : NETS.get(net);
        return record == null ? 0 : record.links.size();
    }

    /** The linked cable node positions of this network, for diagnostic display. */
    public static java.util.List<BlockPos> linkPositions(PowerNet net) {
        java.util.List<BlockPos> positions = new java.util.ArrayList<>();
        NetRecord record = net == null ? null : NETS.get(net);
        if (record != null) for (PowerNode node : record.links) positions.add(node.pos);
        return positions;
    }

    private static Set<PowerNode> links(PowerNet net) {
        NetRecord record = NETS.get(net);
        return record == null ? Collections.emptySet() : record.links;
    }

    /** Number of conductor nodes in the net; used by the game tests and for diagnostics. */
    public static int netNodeCount(PowerNet net) {
        return links(net).size();
    }

    public static int activeNetCount() {
        return NETS.size();
    }

    public static int nodeCount(ResourceKey<Level> dimension) {
        NodeWorld world = WORLDS.get(dimension);
        return world == null ? 0 : world.size();
    }

    /// HANDLER SUBSCRIPTION ///

    /**
     * Replaces the {@code TilePort} subscription pass: every node of the net checks its six
     * neighbours for a loaded {@link IEnergyProvider} or {@link IEnergyReceiver} that accepts the
     * side facing the cable, and subscribes it to the net. Sets keep a handler in exactly once;
     * only the difference to the previous scan is handed to {@link PowerNet}, so machines that
     * disappeared, unloaded or refuse the side are removed again.
     */
    private static void refreshHandlers(ServerLevel level, PowerNet net) {
        NetRecord record = NETS.get(net);
        if (record == null) return;

        Set<IEnergyProvider> providers = new LinkedHashSet<>();
        Set<IEnergyReceiver> receivers = new LinkedHashSet<>();

        for (PowerNode node : record.links) {
            if (node.port instanceof IEnergyProvider provider && provider.isLoaded()) providers.add(provider);
            if (node.port instanceof IEnergyReceiver receiver && receiver.isLoaded()) receivers.add(receiver);
            for (Direction dir : node.connections) {
                BlockPos neighbour = node.pos.relative(dir);
                if (!level.hasChunkAt(neighbour)) continue;
                BlockEntity be = level.getBlockEntity(neighbour);
                if (be == null || be.isRemoved()) continue;
                // TilePort-managed machines subscribe themselves through their own port nodes;
                // the neighbour scan must not bypass their per-cell port conditions.
                if (be instanceof IPortManaged) continue;
                Direction side = dir.getOpposite();
                IEnergyHandler handler = be instanceof IEnergyProxy proxy ? proxy.getEnergyHandler()
                        : be instanceof IEnergyHandler direct ? direct : null;
                // A part shared with an unmigrated machine is skipped only if its core is managed.
                if (handler instanceof IPortManaged) continue;
                if (handler instanceof IEnergyProvider provider && provider.isLoaded() && provider.canConnect(side)) providers.add(provider);
                if (handler instanceof IEnergyReceiver receiver && receiver.isLoaded() && receiver.canConnect(side)) receivers.add(receiver);
            }
        }

        for (IEnergyProvider provider : record.providers) if (!providers.contains(provider)) net.removeProvider(provider);
        for (IEnergyProvider provider : providers) net.addProvider(provider);
        record.providers.clear();
        record.providers.addAll(providers);

        for (IEnergyReceiver receiver : record.receivers) if (!receivers.contains(receiver)) net.removeReceiver(receiver);
        for (IEnergyReceiver receiver : receivers) net.addReceiver(receiver);
        record.receivers.clear();
        record.receivers.addAll(receivers);
    }

    private static void refreshLevelHandlers(ServerLevel level) {
        List<PowerNet> nets = new ArrayList<>();
        for (Map.Entry<PowerNet, NetRecord> entry : NETS.entrySet()) {
            if (entry.getValue().dimension.equals(level.dimension())) nets.add(entry.getKey());
        }
        for (PowerNet net : nets) refreshHandlers(level, net);
    }

    /// MISC ///

    private static NodeWorld world(ResourceKey<Level> dimension) {
        return WORLDS.computeIfAbsent(dimension, key -> new NodeWorld());
    }

    /**
     * Wipes every node, net and subscription. Called on server stop, and by the game tests so
     * static state can never leak between them.
     */
    public static void clearAll() {
        for (NodeWorld world : WORLDS.values()) {
            for (PowerNode node : world.nodes.values()) {
                node.expired = true;
                node.net = null;
            }
        }
        WORLDS.clear();
        for (NetRecord record : NETS.values()) record.links.clear();
        NETS.clear();
        reapTimer = NET_REAP_INTERVAL;
    }
}
