package com.hbm.port.fluid;

import com.hbm.port.api.fluid.IFluidUser;

/**
 * Dummy/part block entity that forwards fluid participation to its core, the 1.20 equivalent of
 * the fluid part of {@code TileEntityProxyCombo} and of the port groups built by
 * {@code TileEntityLoadedBase.setupFluidPorts}.
 *
 * <p>Nodespace resolves proxies to the core before subscribing, so a multi-port machine is counted
 * once per net no matter how many of its port parts touch the same duct, exactly like the original
 * {@code TilePort} which kept one node (and therefore one provider/receiver entry) per tank.</p>
 */
public interface IFluidProxy {
    IFluidUser getFluidCore();
}
