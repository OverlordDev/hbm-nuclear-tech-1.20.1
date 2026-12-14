package com.hbm.port.sound;

import net.minecraftforge.eventbus.api.IEventBus;

public final class SoundRegistration {
    private static boolean registered;

    private SoundRegistration() {}

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        HbmSounds.EVENTS.register(bus);
        registered = true;
    }
}
