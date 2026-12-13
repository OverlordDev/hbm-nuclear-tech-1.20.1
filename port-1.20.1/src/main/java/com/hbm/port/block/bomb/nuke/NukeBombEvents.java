package com.hbm.port.block.bomb.nuke;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Bootstrap for the nuclear bomb slice. {@code HbmPort} belongs to the merge step and must not be
 * edited, so this subscriber registers {@link NukeBombRegistration} on the mod event bus when
 * {@code FMLConstructModEvent} fires - after mod construction and before the registry events.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class NukeBombEvents {
    private NukeBombEvents() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        NukeBombRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
