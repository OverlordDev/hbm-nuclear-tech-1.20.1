package com.hbm.port.api.rtty;

/** Subscriber notified when a queued channel is published by {@link RTTYSystem#updateBroadcastQueue}. */
@FunctionalInterface
public interface RTTYSubscriber {
    void onSignal(net.minecraft.world.level.Level level, String channel, RTTYSystem.Channel message);
}
