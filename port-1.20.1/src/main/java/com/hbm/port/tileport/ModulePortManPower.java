package com.hbm.port.tileport;

import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.api.tile.PortType;
import net.minecraft.server.level.ServerLevel;

/**
 * Port of {@code com.hbm.module.portmanager.ModulePortManPower}: manages the power ports of a
 * machine with a fixed shape. Saves a reference of the {@code PortDef[]} instance defining the
 * shape, so a shape change nukes all ports and re-runs setup. {@link #enabled} mirrors the
 * original field (declared, never read by the original update either).
 */
public class ModulePortManPower {

    protected Object owner;
    protected PortDef[] portReference;

    public TilePort[] powerPorts;
    public boolean[] enabled;
    public boolean input = true;
    public boolean output = true;

    public ModulePortManPower(Object owner) {
        this.owner = owner;
    }

    public ModulePortManPower onlyInput() {
        this.input = true;
        this.output = false;
        return this;
    }

    public ModulePortManPower onlyOutput() {
        this.input = false;
        this.output = true;
        return this;
    }

    public void destroy(ServerLevel level) {
        if (powerPorts != null) for (TilePort port : powerPorts) port.disableIfPresent(level);
    }

    public void update(ServerLevel level, PortDef[] ports) {

        // shape has changed, nuke all ports and run init again
        if (portReference != ports) {
            portReference = ports;

            if (this.powerPorts != null) for (TilePort port : this.powerPorts) {
                if (port != null) port.disableIfPresent(level);
            }

            this.powerPorts = TilePort.manyToMany(owner, ports);

            for (TilePort port : this.powerPorts) {
                port.setupType(PortType.POWER);
            }
        }

        if (this.powerPorts != null) {

            for (TilePort port : this.powerPorts) {
                if (port == null) continue;
                port.update(level);
                // dynamic, there's basically almost no machine that's both
                if (input && owner instanceof IEnergyReceiver) port.checkSubscribe(level);
                if (output && owner instanceof IEnergyProvider) port.checkProvide(level);
            }
        }
    }
}
