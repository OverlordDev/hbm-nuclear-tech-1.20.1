package com.hbm.port.api.rtty;

/** Handle returned by {@link RTTYSystem#subscribe}; closing or unsubscribing detaches the subscriber. */
public final class RTTYSubscription implements AutoCloseable {
    private final net.minecraft.world.level.Level level;
    private final String channel;
    private final RTTYSubscriber subscriber;
    private boolean active = true;

    RTTYSubscription(net.minecraft.world.level.Level level, String channel, RTTYSubscriber subscriber) {
        this.level = level;
        this.channel = channel;
        this.subscriber = subscriber;
    }

    public net.minecraft.world.level.Level level() { return this.level; }
    public String channel() { return this.channel; }
    public boolean active() { return this.active; }
    RTTYSubscriber subscriber() { return this.subscriber; }
    void deactivate() { this.active = false; }

    /** {@link RTTYSystem#unsubscribe}; safe to call more than once. */
    public void unsubscribe() { RTTYSystem.unsubscribe(this); }

    @Override public void close() { unsubscribe(); }
}
