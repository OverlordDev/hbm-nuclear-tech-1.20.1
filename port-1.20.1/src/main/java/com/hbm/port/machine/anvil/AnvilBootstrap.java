package com.hbm.port.machine.anvil;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Standalone bootstrap so the anvil subsystem is registered while HbmPort.java is not yet
 * wired up. HbmPort should still call {@link AnvilRegistration#register(net.minecraftforge.eventbus.api.IEventBus)}
 * exactly once; that call is idempotent and takes precedence.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class AnvilBootstrap {
    private AnvilBootstrap() { }

    @SubscribeEvent
    public static void construct(FMLConstructModEvent event) {
        AnvilRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
