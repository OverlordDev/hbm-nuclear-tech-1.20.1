package com.hbm.port.tileport;

import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.IFluidProvider;
import com.hbm.port.api.fluid.IFluidReceiver;
import com.hbm.port.api.tile.DirPos;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.api.tile.PortType;
import com.hbm.port.energy.PowerNet;
import com.hbm.port.energy.PowerNode;
import com.hbm.port.energy.UniNodespace;
import com.hbm.port.fluid.FluidNet;
import com.hbm.port.fluid.FluidNode;
import com.hbm.port.fluid.FluidNodespace;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/**
 * Port of {@code com.hbm.tileentity.TilePort}: each machine port owns a real UniNodespace node,
 * eliminating in-world neighbour checks. Connections are made when the port node is created and
 * when its type changes; there are no timeouts or constant reconnects.
 *
 * <p>The lifecycle is the original one, instruction for instruction: {@link #update} tracks the
 * node's current net (unsubscribing the owner from the previous net on change), rebuilds the
 * node when {@code needsRebuild} is set, then creates or destroys the node depending on
 * {@link #isEnabled()}. {@link #checkSubscribe} / {@link #checkProvide} (re)subscribe the owner
 * to its net while {@code timeSinceNetworkChange < 2}, which is what makes subscription order -
 * and therefore FIFO order inside the {@code LinkedHashSet} net entries - follow the order in
 * which machines first subscribe after a net change.</p>
 *
 * <p>Adaptations to the port's nodespaces: power ports are single-cell {@link PowerNode}s (the
 * original power ports are built by {@code PortDef.make} from one cell, so the connection
 * directions are the def's directions), fluid ports are multi-position {@link FluidNode}s holding
 * the def's {@link DirPos} connections verbatim. A node already present at the first position is
 * reused, like the original {@code UniNodespace.getNode(world, x, y, z, type)}. The original's
 * {@code DEBUG_PORT_VIEW} particles are not ported.</p>
 */
public class TilePort {

    protected PowerNode powerNode;
    protected FluidNode fluidNode;
    /** The net of the last update, for change tracking; a {@link PowerNet} or {@link FluidNet}. */
    protected Object prevNet;
    protected PortType type;
    public BlockPos[] positions;
    public DirPos[] connections;

    public boolean needsRebuild = false;
    protected boolean isEnabled = true;
    protected int timeSinceNetworkChange = 0;
    /** Usually a block entity, can be a delegate/proxy type object too. */
    protected Object owner;

    /** For the love of god don't change this. */
    public TilePort setupOwner(Object owner) {
        this.owner = owner;
        return this;
    }

    /** This may change over the tile's lifetime; null and NONE types disable this port (group). */
    public TilePort setupType(PortType type) {
        // The original compared provider identity; PortType.fluid() allocates, so compare by value.
        if (this.type == null ? type == null : this.type.equals(type)) return this;
        this.type = type;
        this.needsRebuild = true;
        return this;
    }

    public TilePort setupPort(PortDef def) {
        return this.setupPositions(def.portPositions).setupConnections(def.portConnections);
    }

    /** Ideally only run this once; multiple positions for one port means a passthrough port group. */
    public TilePort setupPositions(BlockPos... pos) {
        this.positions = pos;
        this.needsRebuild = true;
        return this;
    }

    /** Ideally only run this once; ports shouldn't change connectivity without a forced rebuild. */
    public TilePort setupConnections(DirPos... pos) {
        this.connections = pos;
        this.needsRebuild = true;
        return this;
    }

    public void update(ServerLevel level) {
        if (this.positions == null || this.positions.length == 0
                || this.connections == null || this.connections.length == 0
                || this.owner == null) return; // skip ticking if setup isn't complete

        Object current = currentNet();
        if (current != this.prevNet) {
            this.timeSinceNetworkChange = 0;
            // random bullshit go!
            unsubscribe(this.prevNet);
        } else {
            this.timeSinceNetworkChange++;
        }

        this.prevNet = currentNet();

        if (this.needsRebuild) {
            disableIfPresent(level);
            this.needsRebuild = false;
        }

        if (isEnabled()) {
            enableIfMissing(level);
        } else {
            disableIfPresent(level);
        }
    }

    /** The owner's current removal from a net it was subscribed to, power and fluid alike. */
    private void unsubscribe(Object net) {
        if (net == null) return;
        if (net instanceof PowerNet power) {
            if (this.owner instanceof IEnergyReceiver receiver) power.removeReceiver(receiver);
            if (this.owner instanceof IEnergyProvider provider) power.removeProvider(provider);
        } else if (net instanceof FluidNet fluid) {
            if (this.owner instanceof IFluidReceiver receiver) fluid.removeReceiver(receiver);
            if (this.owner instanceof IFluidProvider provider) fluid.removeProvider(provider);
        }
    }

    private Object currentNet() {
        if (this.type != null && this.type.isPower()) {
            return this.powerNode != null && this.powerNode.hasValidNet() ? this.powerNode.net : null;
        }
        return this.fluidNode != null && this.fluidNode.hasValidNet() ? this.fluidNode.net : null;
    }

    public void enableIfMissing(ServerLevel level) {
        if (this.type == null) return;
        if (this.type.isPower()) {
            if (this.powerNode == null || this.powerNode.expired) {
                this.powerNode = UniNodespace.getNode(level, this.positions[0]);
            }
            if (this.powerNode == null || this.powerNode.expired) {
                this.createPowerNode(level);
            }
        } else {
            HbmFluid fluid = this.type.fluid();
            if (fluid == null) return;
            if (this.fluidNode == null || this.fluidNode.expired) {
                FluidNode existing = FluidNodespace.getNode(level, this.positions[0], fluid);
                if (existing != null && existing.occupies(this.positions[0])) this.fluidNode = existing;
            }
            if (this.fluidNode == null || this.fluidNode.expired) {
                this.createFluidNode(level);
            }
        }
    }

    public void disableIfPresent(ServerLevel level) {
        if (this.powerNode != null) {
            UniNodespace.destroyNode(level, this.powerNode);
            this.powerNode = null;
        }
        if (this.fluidNode != null) {
            FluidNodespace.destroyNode(level, this.fluidNode);
            this.fluidNode = null;
        }
    }

    protected void createPowerNode(ServerLevel level) {
        Set<Direction> dirs = new LinkedHashSet<>();
        for (DirPos connection : this.connections) dirs.add(connection.dir());
        this.powerNode = new PowerNode(this.positions[0], dirs.toArray(new Direction[0]));
        UniNodespace.createNode(level, this.powerNode);
    }

    protected void createFluidNode(ServerLevel level) {
        FluidNode.Connection[] cons = new FluidNode.Connection[this.connections.length];
        for (int i = 0; i < cons.length; i++) {
            cons[i] = new FluidNode.Connection(this.connections[i].target(), this.connections[i].dir());
        }
        this.fluidNode = new FluidNode(this.type.fluid(), this.positions, cons);
        FluidNodespace.createNode(level, this.fluidNode);
    }

    public void checkSubscribe(ServerLevel level) {
        if (this.type != null && this.type.isPower()) {
            if (this.powerNode == null) return;
            if (this.timeSinceNetworkChange < 2 && this.powerNode.hasValidNet()
                    && this.owner instanceof IEnergyReceiver receiver) {
                this.powerNode.net.addReceiver(receiver);
            }
        } else {
            if (this.fluidNode == null) return;
            if (this.timeSinceNetworkChange < 2 && this.fluidNode.hasValidNet()
                    && this.owner instanceof IFluidReceiver receiver) {
                this.fluidNode.net.addReceiver(receiver);
            }
        }
    }

    public void checkProvide(ServerLevel level) {
        if (this.type != null && this.type.isPower()) {
            if (this.powerNode == null) return;
            if (this.timeSinceNetworkChange < 2 && this.powerNode.hasValidNet()
                    && this.owner instanceof IEnergyProvider provider) {
                this.powerNode.net.addProvider(provider);
            }
        } else {
            if (this.fluidNode == null) return;
            if (this.timeSinceNetworkChange < 2 && this.fluidNode.hasValidNet()
                    && this.owner instanceof IFluidProvider provider) {
                this.fluidNode.net.addProvider(provider);
            }
        }
    }

    public void forceRebuild() {
        this.needsRebuild = true;
    }

    public void enable() {
        if (!this.isEnabled) {
            this.isEnabled = true;
            this.forceRebuild();
        }
    }

    public void disable() {
        if (this.isEnabled) {
            this.isEnabled = false;
            this.forceRebuild();
        }
    }

    /** The port node is considered active if the type is not null and not the NONE fluid. */
    public boolean isEnabled() {
        if (!this.isEnabled) return false;
        if (this.type == null) return false;
        if (this.type.isNoneFluid()) return false;
        return true;
    }

    /** Turns one PortDef into an array of ports with identical positions and connections (passthrough). */
    public static TilePort[] oneToMany(Object owner, int portCount, PortDef def) {
        TilePort[] ports = new TilePort[portCount];
        for (int i = 0; i < portCount; i++) {
            ports[i] = new TilePort().setupOwner(owner).setupPositions(def.portPositions).setupConnections(def.portConnections);
        }
        return ports;
    }

    /** Turns an array of PortDefs into an array of ports with individual positions (power ports). */
    public static TilePort[] manyToMany(Object owner, PortDef... defs) {
        TilePort[] ports = new TilePort[defs.length];
        for (int i = 0; i < defs.length; i++) {
            ports[i] = new TilePort().setupOwner(owner).setupPositions(defs[i].portPositions).setupConnections(defs[i].portConnections);
        }
        return ports;
    }

    /** The live power net of this port, or {@code null} when there is none. */
    public PowerNet getPowerNet() {
        if (this.powerNode == null || this.powerNode.expired || !this.powerNode.hasValidNet()) return null;
        return this.powerNode.net;
    }

    /** The live fluid net of this port, or {@code null} when there is none. */
    public FluidNet getFluidNet() {
        if (this.fluidNode == null || this.fluidNode.expired || !this.fluidNode.hasValidNet()) return null;
        return this.fluidNode.net;
    }

    /** {@code TilePort.getNetwork()} for either type; {@code null} when the net is absent or invalid. */
    public Object getNetwork() {
        if (this.type != null && this.type.isPower()) return getPowerNet();
        return getFluidNet();
    }

    public Object getOwner() {
        return this.owner;
    }

    public PortType getType() {
        return this.type;
    }

    public int timeSinceNetworkChange() {
        return this.timeSinceNetworkChange;
    }

    public PowerNode powerNode() {
        return this.powerNode;
    }

    public FluidNode fluidNode() {
        return this.fluidNode;
    }
}
