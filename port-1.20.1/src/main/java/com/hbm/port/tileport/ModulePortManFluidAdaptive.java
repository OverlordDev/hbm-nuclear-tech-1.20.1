package com.hbm.port.tileport;

import com.hbm.port.api.tile.PortDef;
import com.hbm.port.api.tile.PortType;
import com.hbm.port.fluid.HbmFluidTank;
import net.minecraft.server.level.ServerLevel;

/**
 * Port of {@code com.hbm.module.portmanager.ModulePortManFluidAdaptive}: manages a fluid port
 * group with a fixed shape. Saves a reference of the {@code PortDef[]} instance defining the
 * shape, so a shape change triggers a rebuild. Node types adjust automatically to the cached
 * tanks' types, and each tank's port can be toggled individually.
 */
public class ModulePortManFluidAdaptive {

    protected Object owner;
    protected PortDef[] portReference;

    public TilePort[] inPorts;
    public HbmFluidTank[] inTanks;
    public boolean[] inEnabled;
    public TilePort[] outPorts;
    public HbmFluidTank[] outTanks;
    public boolean[] outEnabled;

    public ModulePortManFluidAdaptive(Object owner) {
        this.owner = owner;
    }

    public void destroy(ServerLevel level) {
        if (inPorts != null) for (TilePort port : inPorts) if (port != null) port.disableIfPresent(level);
        if (outPorts != null) for (TilePort port : outPorts) if (port != null) port.disableIfPresent(level);
    }

    public ModulePortManFluidAdaptive setInputTanks(HbmFluidTank... tanks) {
        inPorts = new TilePort[tanks.length];
        inTanks = tanks;
        inEnabled = new boolean[tanks.length];
        for (int i = 0; i < inEnabled.length; i++) inEnabled[i] = true;
        return this;
    }

    public void toggleInput(HbmFluidTank input, boolean enabled) {
        if (inTanks == null) return;
        for (int i = 0; i < inEnabled.length; i++) {
            if (inTanks[i] == input) {
                inEnabled[i] = enabled;
                return;
            }
        }
    }

    public ModulePortManFluidAdaptive setOutputTanks(HbmFluidTank... tanks) {
        outPorts = new TilePort[tanks.length];
        outTanks = tanks;
        outEnabled = new boolean[tanks.length];
        for (int i = 0; i < outEnabled.length; i++) outEnabled[i] = true;
        return this;
    }

    public void toggleOutput(HbmFluidTank output, boolean enabled) {
        if (outTanks == null) return;
        for (int i = 0; i < outEnabled.length; i++) {
            if (outTanks[i] == output) {
                outEnabled[i] = enabled;
                return;
            }
        }
    }

    public void update(ServerLevel level, PortDef[] ports) {

        // shape has changed, nuke all ports and run init again
        if (portReference != ports) {
            portReference = ports;

            PortDef unified = PortDef.combine(ports);
            if (inPorts != null) {
                for (int i = 0; i < inPorts.length; i++) {
                    TilePort port = inPorts[i];
                    if (port != null) port.disableIfPresent(level);
                    inPorts[i] = new TilePort().setupOwner(owner).setupType(PortType.fluid(inTanks[i].getTankType()))
                            .setupPositions(unified.portPositions).setupConnections(unified.portConnections);
                }
            }
            if (outPorts != null) {
                for (int i = 0; i < outPorts.length; i++) {
                    TilePort port = outPorts[i];
                    if (port != null) port.disableIfPresent(level);
                    outPorts[i] = new TilePort().setupOwner(owner).setupType(PortType.fluid(outTanks[i].getTankType()))
                            .setupPositions(unified.portPositions).setupConnections(unified.portConnections);
                }
            }
        }

        if (inPorts != null) {
            for (int i = 0; i < inPorts.length; i++) {
                TilePort port = inPorts[i];
                if (port == null) continue;
                port.setupType(PortType.fluid(inTanks[i].getTankType()));
                if (inEnabled[i]) port.enable(); else port.disable();
                port.update(level);
                port.checkSubscribe(level);
            }
        }

        if (outPorts != null) {
            for (int i = 0; i < outPorts.length; i++) {
                TilePort port = outPorts[i];
                if (port == null) continue;
                port.setupType(PortType.fluid(outTanks[i].getTankType()));
                if (outEnabled[i]) port.enable(); else port.disable();
                port.update(level);
                port.checkProvide(level);
            }
        }
    }
}
