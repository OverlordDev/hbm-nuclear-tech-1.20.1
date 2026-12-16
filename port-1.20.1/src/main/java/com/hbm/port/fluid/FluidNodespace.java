package com.hbm.port.fluid;

import com.hbm.port.block.reactorleft.RbmkLoaderBlock;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.fluid.IFluidProvider;
import com.hbm.port.api.fluid.IFluidReceiver;
import com.hbm.port.api.fluid.IFluidUser;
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
 * Port of {@code com.hbm.uninos.UniNodespace} for typed fluid nodes.
 *
 * <p>Every dimension has its own node map and every entry is keyed by position <em>and</em> fluid,
 * so nodes of different fluids or dimensions can never join. Nets are rebuilt whenever the
 * topology changes and are ticked from {@code ServerTickEvent.Start}, before machines.
 *
 * <p>The original subscribes machines through {@code TilePort} proxies. A dedicated port node
 * layer is not ported; the equivalent is made of two pieces: the six neighbours of every node of a
 * net are scanned for {@link IFluidUser} block entities, and {@link IFluidProxy} part blocks
 * resolve to their core, so a multiblock port group still subscribes the machine once per net.
 * The subscription bookkeeping mirrors {@code NodeNet#providerEntries} and
 * {@code NodeNet#receiverEntries}.</p>
 */
public final class FluidNodespace {
    /** How often (in ticks) every net of a dimension re-scans its neighbours for new machines. */
    public static final int HANDLER_REFRESH_INTERVAL = 20;
    /** The original reaps expired links and empty networks every 5 minutes. */
    public static final int NET_REAP_INTERVAL = 5 * 60 * 20;

    private static final Map<ResourceKey<Level>, FluidNodeWorld> WORLDS = new HashMap<>();
    private static final Map<FluidNet, NetRecord> NETS = new IdentityHashMap<>();
    private static int reapTimer = NET_REAP_INTERVAL;

    private FluidNodespace() { }

    /** Everything {@code NodeNet} kept besides the transfer algorithm itself. */
    static final class NetRecord {
        final ResourceKey<Level> dimension;
        final Set<FluidNode> links = new LinkedHashSet<>();
        final Set<IFluidProvider> providers = new LinkedHashSet<>();
        final Set<IFluidReceiver> receivers = new LinkedHashSet<>();

        NetRecord(ResourceKey<Level> dimension) {
            this.dimension = dimension;
        }
    }

    /// NODE ACCESS ///

    public static FluidNode getNode(ServerLevel level, BlockPos pos, HbmFluid fluid) {
        return getNode(level.dimension(), pos, fluid);
    }

    public static FluidNode getNode(ResourceKey<Level> dimension, BlockPos pos, HbmFluid fluid) {
        FluidNodeWorld world = WORLDS.get(dimension);
        return world == null ? null : world.nodes.get(new FluidNodeKey(pos, fluid));
    }

    public static void createNode(ServerLevel level, FluidNode node) {
        createNode(level.dimension(), node);
    }

    public static void createNode(ResourceKey<Level> dimension, FluidNode node) {
        node.expired = false;
        world(dimension).pushNode(node);
    }

    public static void destroyNode(ServerLevel level, FluidNode node) {
        if (node == null) return;
        destroyNode(level.dimension(), node);
    }

    public static void destroyNode(ResourceKey<Level> dimension, FluidNode node) {
        if (node == null) return;
        FluidNodeWorld world = WORLDS.get(dimension);
        if (world == null) return;
        popNode(world, node);
    }

    /** Used when only the position and type are known, e.g. after a duct's type changed. */
    public static void destroyNode(ServerLevel level, BlockPos pos, HbmFluid fluid) {
        FluidNode node = getNode(level, pos, fluid);
        if (node != null) destroyNode(level, node);
    }

    /** {@code UniNodeWorld.popNode}: destroys the node's whole net, which the remaining nodes rebuild. */
    private static void popNode(FluidNodeWorld world, FluidNode node) {
        if (node.expired) return;
        FluidNet net = node.net;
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
        FluidNodeWorld world = WORLDS.get(level.dimension());
        if (world == null) return;

        // A multi-position node appears once per position; dedupe before touching its net.
        for (FluidNode node : new LinkedHashSet<>(world.nodes.values())) {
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
        for (FluidNet net : NETS.keySet()) net.resetTrackers();
        for (FluidNet net : NETS.keySet()) net.update();

        if (reapTimer <= 0) {
            reapTimer = NET_REAP_INTERVAL;
            for (Map.Entry<FluidNet, NetRecord> entry : new ArrayList<>(NETS.entrySet())) {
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
     * neighbour nodes of the same fluid and join their nets. Nodes that are left without a valid
     * net afterwards get a fresh one so they can re-check their neighbours on the following pass.
     */
    private static void checkNodeConnection(ServerLevel level, FluidNode node) {
        for (FluidNode.Connection connection : node.connections) {
            FluidNode neighbour = getNode(level, connection.target(), node.fluid);
            if (neighbour == null) continue;
            if (neighbour.hasValidNet() && neighbour.net == node.net) continue;
            if (checkConnection(neighbour, connection)) connectToNode(level, node, neighbour);
        }

        if (!node.hasValidNet()) joinLink(level, createNet(level.dimension(), node.fluid), node);
    }

    /**
     * {@code UniNodespace.checkConnection} with {@code skipSideCheck == false}: the other node must
     * occupy the targeted position and offer the opposite direction. This mutual check is what
     * stops ducts from linking through a third block.
     */
    public static boolean checkConnection(FluidNode connectsTo, FluidNode.Connection connectFrom) {
        if (!connectsTo.occupies(connectFrom.target())) return false;
        Direction connectDir = connectFrom.dir();
        for (FluidNode.Connection revCon : connectsTo.connections) {
            Direction revDir = revCon.dir();
            if (connectDir == null || revDir == null) {
                // ForgeDirection.UNKNOWN: the target offset is zero on both sides, so equal targets link.
                if (connectDir == null && revDir == null && revCon.target().equals(connectFrom.target())) return true;
                continue;
            }
            // original: revCon.pos - revCon.dir == connectFrom.pos && revCon.dir == opposite
            Direction reverse = connectDir.getOpposite();
            if (revDir == reverse && revCon.target().relative(reverse.getOpposite()).equals(connectFrom.target())) return true;
        }
        return false;
    }

    /** {@code UniNodespace.connectToNode}: links two nodes, joining their nets when both have one. */
    private static void connectToNode(ServerLevel level, FluidNode origin, FluidNode connection) {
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
    private static void joinLink(ServerLevel level, FluidNet net, FluidNode node) {
        if (node.net != null && node.net != net) leaveLink(node.net, node);
        links(net).add(node);
        node.setNet(net);
        refreshHandlers(level, net);
    }

    /** {@code NodeNet.leaveLink}. */
    private static void leaveLink(FluidNet net, FluidNode node) {
        links(net).remove(node);
        if (node.net == net) node.setNet(null);
    }

    /** {@code NodeNet.joinNetworks}: folds {@code other} into {@code target} and destroys it. */
    private static void joinNetworks(ServerLevel level, FluidNet target, FluidNet other) {
        if (target == other) return;
        NetRecord targetRecord = NETS.get(target);
        NetRecord otherRecord = NETS.get(other);
        if (targetRecord == null || otherRecord == null) return;

        for (FluidNode node : new ArrayList<>(otherRecord.links)) {
            targetRecord.links.add(node);
            node.setNet(target);
        }
        otherRecord.links.clear();

        // The target's rebuild re-derives the union of both handler sets from the merged topology.
        for (IFluidProvider provider : otherRecord.providers) other.removeProvider(provider);
        for (IFluidReceiver receiver : otherRecord.receivers) other.removeReceiver(receiver);
        NETS.remove(other);
        refreshHandlers(level, target);
    }

    /** {@code NodeNet.destroy()}: invalidates the net and detaches every link. */
    private static void destroyNet(FluidNet net) {
        NetRecord record = NETS.remove(net);
        if (record == null) return;
        for (FluidNode node : new ArrayList<>(record.links)) if (node.net == net) node.setNet(null);
        record.links.clear();
        for (IFluidProvider provider : record.providers) net.removeProvider(provider);
        for (IFluidReceiver receiver : record.receivers) net.removeReceiver(receiver);
        record.providers.clear();
        record.receivers.clear();
    }

    /// NETS ///

    private static FluidNet createNet(ResourceKey<Level> dimension, HbmFluid fluid) {
        FluidNet net = new FluidNet(fluid);
        NETS.put(net, new NetRecord(dimension));
        return net;
    }

    public static boolean isActiveNet(FluidNet net) {
        return net != null && NETS.containsKey(net);
    }

    private static Set<FluidNode> links(FluidNet net) {
        NetRecord record = NETS.get(net);
        return record == null ? Collections.emptySet() : record.links;
    }

    /** Number of conductor nodes in the net; used by the game tests and for diagnostics. */
    public static int netNodeCount(FluidNet net) {
        return links(net).size();
    }

    public static int activeNetCount() {
        return NETS.size();
    }

    public static int nodeCount(ResourceKey<Level> dimension) {
        FluidNodeWorld world = WORLDS.get(dimension);
        return world == null ? 0 : world.size();
    }

    /** The conductor nodes of a net (original {@code NodeNet.links}); empty for an unknown net. */
    public static Set<FluidNode> netLinks(FluidNet net) {
        NetRecord record = NETS.get(net);
        return record == null ? Collections.emptySet() : new LinkedHashSet<>(record.links);
    }

    /** The subscribed receivers of a net (original {@code NodeNet.receiverEntries}). */
    public static Set<IFluidReceiver> netReceivers(FluidNet net) {
        NetRecord record = NETS.get(net);
        return record == null ? Collections.emptySet() : new LinkedHashSet<>(record.receivers);
    }

    /**
     * Every active net of the level's dimension that carries the given fluid and currently has
     * the provider subscribed. Used by the RBMK boiler meltdown to gather the original
     * {@code pipes} set from its outgoing steam connections.
     */
    public static Set<FluidNet> providerNets(ServerLevel level, IFluidProvider provider, HbmFluid fluid) {
        Set<FluidNet> result = new LinkedHashSet<>();
        for (Map.Entry<FluidNet, NetRecord> entry : NETS.entrySet()) {
            NetRecord record = entry.getValue();
            if (!record.dimension.equals(level.dimension())) continue;
            if (entry.getKey().getType() != fluid) continue;
            if (record.providers.contains(provider) || entry.getKey().getProviderEntries().contains(provider)) {
                result.add(entry.getKey());
            }
        }
        return result;
    }

    /// HANDLER SUBSCRIPTION ///

    /**
     * Replaces the {@code TilePort} subscription pass: every node of the net checks its six
     * neighbours for a loaded {@link IFluidUser} that accepts this net's fluid on the side facing
     * the duct, and subscribes it as provider and/or receiver. An {@link IFluidProxy} is resolved
     * to its core first, so the seven port parts of a multiblock all subscribe the same core and
     * the identity sets keep it in exactly once, just like the original one-node-per-tank port
     * group. Only the difference to the previous scan is handed to {@link FluidNet}, so machines
     * that disappeared, unloaded or refuse the fluid are removed again.
     */
    private static void refreshHandlers(ServerLevel level, FluidNet net) {
        NetRecord record = NETS.get(net);
        if (record == null) return;

        Set<IFluidProvider> providers = new LinkedHashSet<>();
        Set<IFluidReceiver> receivers = new LinkedHashSet<>();

        for (FluidNode node : record.links) {
            for (FluidNode.Connection connection : node.connections) {
                BlockPos neighbour = connection.target();
                if (!level.hasChunkAt(neighbour)) continue;
                BlockEntity be = level.getBlockEntity(neighbour);
                // A direction-less connection (pipe anchor link or pump self reference) exposes no
                // block face; implementations that accept it get side == null.
                Direction side = connection.dir() == null ? null : connection.dir().getOpposite();
                IFluidUser user;
                if (be == null && level.getBlockState(neighbour).getBlock() instanceof RbmkLoaderBlock loader) {
                    user = loader.resolve(level, neighbour, node.fluid, side);
                } else {
                    if (be == null || be.isRemoved()) continue;
                    user = resolveUser(be);
                }
                if (user == null || !user.isLoaded() || !user.canConnect(node.fluid, side)) continue;
                if (user instanceof IFluidProvider provider) providers.add(provider);
                if (user instanceof IFluidReceiver receiver) receivers.add(receiver);
            }
        }

        for (IFluidProvider provider : record.providers) if (!providers.contains(provider)) net.removeProvider(provider);
        for (IFluidProvider provider : providers) net.addProvider(provider);
        record.providers.clear();
        record.providers.addAll(providers);

        for (IFluidReceiver receiver : record.receivers) if (!receivers.contains(receiver)) net.removeReceiver(receiver);
        for (IFluidReceiver receiver : receivers) net.addReceiver(receiver);
        record.receivers.clear();
        record.receivers.addAll(receivers);
    }

    private static void refreshLevelHandlers(ServerLevel level) {
        List<FluidNet> nets = new ArrayList<>();
        for (Map.Entry<FluidNet, NetRecord> entry : NETS.entrySet()) {
            if (entry.getValue().dimension.equals(level.dimension())) nets.add(entry.getKey());
        }
        for (FluidNet net : nets) refreshHandlers(level, net);
    }

    /** {@code IEnergyProxy} equivalent: part block entities forward to their core. */
    private static IFluidUser resolveUser(BlockEntity be) {
        // TilePort-managed machines subscribe themselves through their own port nodes;
        // the neighbour scan must not bypass their per-cell port conditions. A part shared
        // with an unmigrated machine (deuterium) is skipped only when its core is managed.
        if (be instanceof IPortManaged) return null;
        IFluidUser user = be instanceof IFluidProxy proxy ? proxy.getFluidCore()
                : be instanceof IFluidUser direct ? direct : null;
        return user instanceof IPortManaged ? null : user;
    }

    /// MISC ///

    private static FluidNodeWorld world(ResourceKey<Level> dimension) {
        return WORLDS.computeIfAbsent(dimension, key -> new FluidNodeWorld());
    }

    /**
     * Wipes every node, net and subscription. Called on server stop, and by the game tests so
     * static state can never leak between them.
     */
    public static void clearAll() {
        for (FluidNodeWorld world : WORLDS.values()) {
            for (FluidNode node : world.nodes.values()) {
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
