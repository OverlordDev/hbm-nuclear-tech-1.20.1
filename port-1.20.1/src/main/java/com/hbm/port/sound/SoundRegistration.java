package com.hbm.port.sound;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class SoundRegistration {
    private static boolean registered;

    private SoundRegistration() {}

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        HbmSounds.EVENTS.register(bus);
        registered = true;
    }

    @SubscribeEvent
    public static void construct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
