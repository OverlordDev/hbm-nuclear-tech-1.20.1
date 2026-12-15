package com.hbm.port.tileport;

import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.api.fluid.IFluidStandardSender;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.api.tile.PortType;
import com.hbm.port.fluid.HbmFluidTank;
import net.minecraft.server.level.ServerLevel;

/**
 * Port of the port-setup block of {@code TileEntityLoadedBase}: owns the power, fluid-in and
 * fluid-out {@link TilePort} groups of one machine and drives them per tick with the original
 * call shapes - {@code setupAllPorts}, {@code updateAllPorts}, {@code updatePortFIFO} (fluid in,
 * then fluid out), {@code updatePortPIFIFO} (power in last) and {@code updatePortPOFIFO} (power
 * out last). Setup is a no-op once a group exists, exactly like the original.
 *
 * <p>Tank arrays come from the owner's {@link IFluidStandardReceiver} / {@link IFluidStandardSender}
 * methods unless a machine pins them through {@link #setupFluidInPorts} / {@link #setupFluidOutPorts};
 * the pinned arrays are then the ones {@link #updatePortFIFO} subscribes, mirroring the original
 * machines whose interface tank sets differ from their port tank sets (chemical factory coolant).</p>
 */
public class MachinePorts {
    public TilePort[] powerPorts;
    public TilePort[] fluidInPorts;
    public TilePort[] fluidOutPorts;

    private final Object owner;
    private HbmFluidTank[] inTanks;
    private HbmFluidTank[] outTanks;

    public MachinePorts(Object owner) {
        this.owner = owner;
    }

    public Object owner() {
        return this.owner;
    }

    /// SETUP ///

    /** Sets up power, fluid in (if valid) and fluid out (if valid) ports. */
    public void setupAllPorts(PortDef[] ports) {
        if (ports == null || ports.length == 0) return;
        this.setupPowerPorts(ports);
        this.setupFluidPorts(ports);
    }

    /** Sets up only the power ports with many-to-many rules (no passthrough, all ports separate). */
    public void setupPowerPorts(PortDef[] ports) {
        if (powerPorts != null) return;
        powerPorts = TilePort.manyToMany(owner, ports);
        for (TilePort port : powerPorts) {
            port.setupType(PortType.POWER);
        }
    }

    /** Sets up fluid in (if valid) and fluid out (if valid) ports from the owner's tank sets. */
    public void setupFluidPorts(PortDef[] ports) {
        if (owner instanceof IFluidStandardReceiver receiver) this.setupFluidInPorts(receiver.getReceivingTanks(), PortDef.combine(ports));
        if (owner instanceof IFluidStandardSender sender) this.setupFluidOutPorts(sender.getSendingTanks(), PortDef.combine(ports));
    }

    public void setupFluidInPorts(HbmFluidTank[] tanks, PortDef ports) {
        if (fluidInPorts != null) return;
        this.inTanks = tanks;
        fluidInPorts = TilePort.oneToMany(owner, tanks.length, ports);
        for (int i = 0; i < fluidInPorts.length; i++) {
            fluidInPorts[i].setupType(PortType.fluid(tanks[i].getTankType()));
        }
    }

    public void setupFluidOutPorts(HbmFluidTank[] tanks, PortDef ports) {
        if (fluidOutPorts != null) return;
        this.outTanks = tanks;
        fluidOutPorts = TilePort.oneToMany(owner, tanks.length, ports);
        for (int i = 0; i < fluidOutPorts.length; i++) {
            fluidOutPorts[i].setupType(PortType.fluid(tanks[i].getTankType()));
        }
    }

    /// UPDATE ///

    public void updateAllPorts(ServerLevel level) {
        if (powerPorts != null) for (TilePort port : powerPorts) port.update(level);
        if (fluidInPorts != null) for (TilePort port : fluidInPorts) port.update(level);
        if (fluidOutPorts != null) for (TilePort port : fluidOutPorts) port.update(level);
    }

    /** Fluid in, fluid out. */
    public void updatePortFIFO(ServerLevel level) {
        this.updateAllPorts(level);
        HbmFluidTank[] in = this.inTanks != null ? this.inTanks
                : owner instanceof IFluidStandardReceiver receiver ? receiver.getReceivingTanks() : null;
        HbmFluidTank[] out = this.outTanks != null ? this.outTanks
                : owner instanceof IFluidStandardSender sender ? sender.getSendingTanks() : null;
        if (in != null) this.receiveFluid(in, level);
        if (out != null) this.provideFluid(out, level);
    }

    /** Power in, fluid in, fluid out. */
    public void updatePortPIFIFO(ServerLevel level) {
        this.updatePortFIFO(level);
        this.receivePower(level);
    }

    /** Power out, fluid in, fluid out. */
    public void updatePortPOFIFO(ServerLevel level) {
        this.updatePortFIFO(level);
        this.providePower(level);
    }

    public void receivePower(ServerLevel level) {
        if (powerPorts == null) return;
        if (owner instanceof IEnergyReceiver) for (TilePort port : powerPorts) port.checkSubscribe(level);
    }

    public void providePower(ServerLevel level) {
        if (powerPorts == null) return;
        if (owner instanceof IEnergyProvider) for (TilePort port : powerPorts) port.checkProvide(level);
    }

    public void provideFluid(HbmFluidTank[] tanks, ServerLevel level) {
        provideFluid(tanks, this.fluidOutPorts, level);
    }

    public void provideFluid(HbmFluidTank[] tanks, TilePort[] ports, ServerLevel level) {
        if (ports == null || ports.length != tanks.length) return;

        for (int i = 0; i < ports.length; i++) {
            ports[i].setupType(PortType.fluid(tanks[i].getTankType()));
            if (!ports[i].needsRebuild) ports[i].checkProvide(level);
        }
    }

    public void receiveFluid(HbmFluidTank[] tanks, ServerLevel level) {
        receiveFluid(tanks, this.fluidInPorts, level);
    }

    public void receiveFluid(HbmFluidTank[] tanks, TilePort[] ports, ServerLevel level) {
        if (ports == null || ports.length != tanks.length) return;

        for (int i = 0; i < ports.length; i++) {
            ports[i].setupType(PortType.fluid(tanks[i].getTankType()));
            if (!ports[i].needsRebuild) ports[i].checkSubscribe(level);
        }
    }

    /// DESTROY ///

    public void destroyAllPorts(ServerLevel level) {
        if (powerPorts != null) for (int i = 0; i < powerPorts.length; i++) {
            powerPorts[i].disableIfPresent(level);
            powerPorts[i] = null;
        }
        if (fluidInPorts != null) for (int i = 0; i < fluidInPorts.length; i++) {
            fluidInPorts[i].disableIfPresent(level);
            fluidInPorts[i] = null;
        }
        if (fluidOutPorts != null) for (int i = 0; i < fluidOutPorts.length; i++) {
            fluidOutPorts[i].disableIfPresent(level);
            fluidOutPorts[i] = null;
        }
        powerPorts = null;
        fluidInPorts = null;
        fluidOutPorts = null;
    }
}
