package com.hbm.port.block.legacy3;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

/** Client-only packet landing for {@link Legacy3Network}. */
public final class Legacy3ClientHandler {
    private Legacy3ClientHandler() { }

    static void handleRadarSync(Legacy3Network.RadarSyncMessage message) {
        Level level = Minecraft.getInstance().level;
        if (level == null) return;
        if (level.getBlockEntity(message.pos) instanceof TrackingRadarEntity radar) {
            radar.applySync(message.power, message.mode, message.secondaryTimer, message.tertiaryTimer,
                    message.progress, message.wasActive, message.known);
        }
    }
}
