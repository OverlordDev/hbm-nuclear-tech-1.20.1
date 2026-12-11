package com.hbm.port.energy;

import com.hbm.port.api.energy.IEnergyHandler;

/**
 * Dummy/part block entity that forwards energy participation to its core, the 1.20 equivalent of
 * the power part of {@code TileEntityProxyCombo}. Nodespace resolves proxies to the core so a
 * multi-port machine is still counted once per net.
 */
public interface IEnergyProxy {
    IEnergyHandler getEnergyHandler();
}
