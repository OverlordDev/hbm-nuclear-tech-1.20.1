package com.hbm.port.block.drone;

import com.hbm.port.block.drone.DockEntity.Request;
import com.hbm.port.block.drone.DroneRegistration.Role;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

abstract class DroneNode extends BlockEntity {
    record Node(Role role, boolean active, Set<BlockPos> links, List<Request> requests, List<ItemStack> offers, long lease) {
        boolean relay() { return role == Role.DOCK || role == Role.WAYPOINT; }
    }

    // Per-level leases contain snapshots only, never a reference back to the level.
    private static final Map<Level, Map<ChunkPos, Map<BlockPos, Node>>> NETWORKS = new WeakHashMap<>();
    private final Set<BlockPos> known = new HashSet<>();
    private final Set<BlockPos> reachable = new HashSet<>();
    final Role role;

    DroneNode(Role role, BlockPos pos, BlockState state) {
        super(role.entity.get(), pos, state);
        this.role = role;
    }

    public BlockPos getPoint() { return worldPosition.above(); }
    List<Request> requests() { return List.of(); }
    List<ItemStack> offers() { return List.of(); }

    static void tick(Level level, BlockPos pos, BlockState state, DroneNode tile) {
        if (level.getGameTime() % 20 == 0) {
            tile.refresh();
            tile.onDispatchTick();
        }
    }

    /** Twenty-tick hook after the network refresh; the dock overrides it to dispatch drones. */
    void onDispatchTick() { }

    static String describe(Level level) {
        var chunks = NETWORKS.get(level);
        if (chunks == null) return "no network";
        StringBuilder out = new StringBuilder("time=" + level.getGameTime());
        chunks.values().forEach(nodes -> nodes.forEach((point, node) -> out.append(" [").append(point.toShortString()).append(' ').append(node).append(']')));
        return out.toString();
    }

    Map<BlockPos, Node> local(int radius) {
        Map<BlockPos, Node> result = new HashMap<>();
        var chunks = NETWORKS.get(level);
        if (chunks == null) return result;
        ChunkPos center = new ChunkPos(worldPosition);
        // Game time, not wall clock: below 10 TPS a two second lease would expire between refreshes.
        long cutoff = level.getGameTime() - 40;
        for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
            ChunkPos chunk = new ChunkPos(center.x + x, center.z + z);
            var nodes = chunks.get(chunk);
            if (nodes == null) continue;
            nodes.values().removeIf(node -> node.lease < cutoff);
            if (nodes.isEmpty()) chunks.remove(chunk);
            else result.putAll(nodes);
        }
        return result;
    }

    void refresh() {
        BlockPos point = getPoint();
        Node self = new Node(role, !level.hasNeighborSignal(worldPosition), Set.copyOf(reachable), requests(), offers(), level.getGameTime());
        NETWORKS.computeIfAbsent(level, k -> new HashMap<>()).computeIfAbsent(new ChunkPos(point), k -> new HashMap<>()).put(point, self);
        Map<BlockPos, Node> neighbors = local(2);
        neighbors.remove(point);
        known.retainAll(neighbors.keySet());
        int limit = 5;
        for (var entry : neighbors.entrySet()) {
            if ((self.relay() || entry.getValue().relay()) && known.add(entry.getKey()) && --limit == 0) break;
        }
        reachable.clear();
        for (BlockPos other : known) if (hasPath(level, point, other)) reachable.add(other);
    }

    static boolean hasPath(Level level, BlockPos a, BlockPos b) {
        Vec3 start = Vec3.atCenterOf(a), end = Vec3.atCenterOf(b);
        return start.distanceTo(end) <= 24 && clear(level, start, end) && clear(level, end, start);
    }

    private static boolean clear(Level level, Vec3 start, Vec3 end) {
        return level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, null)).getType() == HitResult.Type.MISS;
    }

    // As in generatePath, the returned list excludes both endpoints.
    static List<BlockPos> path(BlockPos from, BlockPos to, Map<BlockPos, Node> nodes) {
        List<List<BlockPos>> paths = List.of(List.of(from));
        depth: for (int i = 0; i < 10; i++) {
            int brake = 1000;
            List<List<BlockPos>> next = new ArrayList<>();
            for (var path : paths) {
                Node tail = nodes.get(path.get(path.size() - 1));
                if (tail == null) continue;
                for (BlockPos link : tail.links) {
                    if (nodes.containsKey(link)) {
                        if (link.equals(to)) return path.subList(1, path.size());
                        var extended = new ArrayList<>(path);
                        extended.add(link);
                        next.add(extended);
                    }
                    if (--brake == 0) continue depth;
                }
            }
            paths = next;
        }
        return null;
    }

    record Route(List<BlockPos> pickup, Request request, List<BlockPos> unload, List<BlockPos> dock) { }

    // Called by the dock dispatch (DockEntity.onDispatchTick) after checking the drone stack.
    Route plan() {
        if (role != Role.DOCK) return null;
        Map<BlockPos, Node> nodes = local(5);
        List<BlockPos> requests = new ArrayList<>(), offers = new ArrayList<>();
        nodes.forEach((p, node) -> {
            if (node.role == Role.REQUESTER) requests.add(p);
            if (node.role == Role.PROVIDER) offers.add(p);
        });
        for (int attempt = 0; attempt < 5; attempt++) {
            Collections.shuffle(requests);
            Collections.shuffle(offers);
            BlockPos end = requests.stream().filter(p -> nodes.get(p).active && !nodes.get(p).requests.isEmpty()).findFirst().orElse(null);
            if (end == null) break;
            List<Request> choices = nodes.get(end).requests;
            Request item = choices.get(level.random.nextInt(choices.size()));
            for (BlockPos source : offers) {
                Node offer = nodes.get(source);
                if (!offer.active || offer.offers.stream().noneMatch(item::matches)) continue;
                var a = leg(getPoint(), source, nodes);
                var b = leg(source, end, nodes);
                var c = leg(end, getPoint(), nodes);
                if (a != null && b != null && c != null) return new Route(a, item, b, c);
                break;
            }
        }
        return null;
    }

    private static List<BlockPos> leg(BlockPos from, BlockPos to, Map<BlockPos, Node> nodes) {
        var path = path(from, to, nodes);
        if (path == null) return null;
        var result = new ArrayList<>(path);
        result.add(to);
        return result;
    }
}
