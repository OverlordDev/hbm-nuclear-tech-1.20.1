package com.hbm.port.machine.satellite;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/**
 * Client-only packet sink: applies radar state to the open map view and opens the satellite
 * coordinate screen. Kept apart from the message classes so a dedicated server never loads a
 * client class (the callers go through {@code DistExecutor.unsafeRunWhenOn}).
 */
public final class SatelliteClientHandler {
    private SatelliteClientHandler() { }

    public static void handleRadarState(SatelliteNetwork.RadarStateMessage message) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        if (!(player.containerMenu instanceof RadarViewMenu menu) || !menu.matches(message.pos())) return;

        if (message.action() == SatelliteNetwork.RadarStateMessage.ACTION_FULL_MAP) {
            menu.applyFullMap(message.map());
        } else if (message.action() == SatelliteNetwork.RadarStateMessage.ACTION_SLICE) {
            menu.applySlice(message.index(), message.map());
        } else {
            menu.setEntries(message.entries());
        }
    }
}
