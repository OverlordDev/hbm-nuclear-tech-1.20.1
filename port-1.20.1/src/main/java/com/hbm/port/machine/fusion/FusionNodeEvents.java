package com.hbm.port.machine.fusion;

import com.hbm.port.HbmPort;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge-bus side of the fusion node space: the two provider nets have no update pass of their own
 * (the original {@code KlystronNetwork.update()} and {@code PlasmaNetwork.update()} are empty), so
 * the only global hook needed is dropping the runtime state with the server.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FusionNodeEvents {
    private FusionNodeEvents() { }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        FusionNodes.clearAll();
    }
}
