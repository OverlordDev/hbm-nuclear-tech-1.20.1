package com.hbm.port.radiation.contamination;

import com.hbm.port.HbmPort;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.eventbus.api.IEventBus;

/**
 * Mod-bus registration for the contamination capability. Only listeners are added here, no
 * registry entries: the original contamination system had no blocks or items of its own.
 *
 * <p>HbmPort must not be edited by this slice, so {@link com.hbm.port.radiation.RadiationRegistration}
 * chains {@link #register(IEventBus)} the same way the radiation slice is chained from HbmPort.
 * The Forge-bus side (capability attachment) lives in {@link ContaminationEvents}.</p>
 */
public final class ContaminationRegistration {
    private static boolean registered;

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        modBus.addListener(ContaminationRegistration::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.register(EntityContamination.class);
    }

    private ContaminationRegistration() { }
}
