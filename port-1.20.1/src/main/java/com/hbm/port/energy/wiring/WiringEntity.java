package com.hbm.port.energy.wiring;

import com.hbm.port.api.energy.IEnergyConnector;
import com.hbm.port.energy.PowerNode;
import com.hbm.port.energy.UniNodespace;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class WiringEntity extends BlockEntity implements IEnergyConnector {
    private static final int[] COLORS = {15790320, 15435844, 12801229, 6719955, 14602026, 4312372, 14188952, 4408131,
            11250603, 2651799, 8073150, 2437522, 5320730, 3887386, 11743532, 1973019};
    final Set<BlockPos> links = new LinkedHashSet<>();
    final List<PowerNode> nodes = new ArrayList<>();
    protected final int range;
    final Separator separator;
    int color;

    WiringEntity(BlockPos pos, BlockState state) {
        this(WiringRegistration.WIRE.get(), pos, state);
    }

    protected WiringEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        range = ((WiringBlock) state.getBlock()).range;
        separator = range == 0 ? new Separator(this) : null;
    }

    protected Direction facing() { return getBlockState().getValue(WiringBlock.FACING); }

    @Override public boolean canConnect(Direction side) {
        if (side == null) return false;
        return switch (range) {
            case 0 -> side.getAxis() == separator.outputDirection().getAxis();
            case 25 -> side != Direction.DOWN;
            case 20 -> true;
            default -> side == facing().getOpposite();
        };
    }

    protected Vec3 point() {
        Vec3 center = Vec3.atCenterOf(worldPosition);
        return switch (range) {
            case 20 -> center.add(0, 4.75, 0);
            case 25 -> center.add(0, 5, 0);
            case 100 -> center.relative(facing(), 0.375);
            default -> center;
        };
    }

    protected int width() { return range == 20 ? 4 : 1; }
    protected Vec3 mount(int index) {
        if (range != 20) return point();
        Direction axis = facing().getAxis() == Direction.Axis.X ? Direction.NORTH : Direction.EAST;
        return point().relative(axis, (index < 2 ? 1 : -1) * (0.5 + index % 2));
    }

    public int connect(WiringEntity other) {
        if (separator != null || other.separator != null || width() != other.width()) return 1;
        if (other == this) return 2;
        if (point().distanceTo(other.point()) > Math.min(range, other.range)) return 3;
        addLink(other.worldPosition);
        other.addLink(worldPosition);
        return 0;
    }

    private void addLink(BlockPos pos) {
        links.add(pos);
        if (!nodes.isEmpty()) {
            nodes.get(0).wireLinks.add(pos);
            nodes.get(0).recentlyChanged = true;
        }
        sync();
    }

    void disconnect() {
        for (BlockPos p : links) {
            if (level.getBlockEntity(p) instanceof WiringEntity other && other != this) {
                other.links.remove(worldPosition);
                if (!other.nodes.isEmpty()) other.nodes.get(0).wireLinks.remove(worldPosition);
                other.sync();
            }
        }
        links.clear();
        clearNodes();
    }

    boolean dye(ItemStack stack) {
        if (!(stack.getItem() instanceof DyeItem dye)) return false;
        int next = COLORS[dye.getDyeColor().getId()];
        if (color == next) return false;
        if (!level.isClientSide) {
            stack.shrink(1);
            color = next;
            sync();
        }
        return true;
    }

    void sync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WiringEntity entity) {
        if (!(level instanceof ServerLevel server)) return;
        if (entity.nodes.isEmpty() || entity.nodes.get(0).expired) entity.createNodes(server);
        if (entity.separator != null) entity.separator.tick(server, entity.nodes.get(1));
    }

    protected Direction[] sides() {
        return switch (range) {
            case 25 -> new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
            case 20 -> new Direction[0];
            default -> new Direction[] {facing().getOpposite()};
        };
    }

    private void createNodes(ServerLevel server) {
        clearNodes();
        if (separator != null) {
            Direction out = separator.outputDirection();
            PowerNode input = new PowerNode(worldPosition.relative(out.getOpposite()), out.getOpposite());
            PowerNode output = new PowerNode(worldPosition.relative(out), out);
            input.port = separator.input;
            output.port = separator.output;
            nodes.add(input);
            nodes.add(output);
        } else {
            PowerNode core = new PowerNode(worldPosition, sides());
            core.wireLinks = links;
            nodes.add(core);
            if (range == 20) {
                // The four conductor proxies belong to the same original multi-position node.
                Set<BlockPos> targets = new LinkedHashSet<>(links);
                for (int x : new int[] {-1, 1}) for (int z : new int[] {-1, 1}) {
                    PowerNode corner = new PowerNode(worldPosition.offset(x, 0, z), x > 0 ? Direction.EAST : Direction.WEST,
                            z > 0 ? Direction.SOUTH : Direction.NORTH);
                    corner.wireLinks = Set.of(worldPosition);
                    targets.add(corner.pos);
                    nodes.add(corner);
                }
                core.wireLinks = targets;
            }
        }
        for (PowerNode node : nodes) UniNodespace.createNode(server, node);
    }

    private void clearNodes() {
        if (level instanceof ServerLevel server) for (PowerNode node : nodes) UniNodespace.destroyNode(server, node);
        nodes.clear();
    }

    @Override public void setRemoved() { clearNodes(); super.setRemoved(); }
    @Override public void onChunkUnloaded() { clearNodes(); super.onChunkUnloaded(); }
    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = saveWithoutMetadata();
        if (separator != null) {
            tag.putBoolean("redstone", separator.redstone);
            tag.putLong("tick", separator.lastTick());
            tag.putLong("second", separator.second);
        }
        return tag;
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (separator != null) separator.save(tag);
        tag.putInt("color", color);
        tag.putInt("conCount", links.size());
        int i = 0;
        for (BlockPos p : links) tag.putIntArray("con" + i++, new int[] {p.getX(), p.getY(), p.getZ()});
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        if (separator != null) separator.load(tag);
        color = tag.getInt("color");
        links.clear();
        for (int i = 0; i < tag.getInt("conCount"); i++) {
            int[] p = tag.getIntArray("con" + i);
            if (p.length == 3) links.add(new BlockPos(p[0], p[1], p[2]));
        }
    }
}
