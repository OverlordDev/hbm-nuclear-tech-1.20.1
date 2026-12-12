package com.hbm.port.machine.radutil;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Slice-local bootstrap: {@code HbmPort} is not edited by this slice, so the radutil registration
 * is attached to the mod event bus from the mod construction event. That runs after every mod
 * constructor and before the registry events, so the deferred registers are in place when Forge
 * freezes the registries. A later merge can call {@link RadUtilRegistration#register} directly; the
 * guard makes that a no-op.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class RadUtilBootstrap {
    private RadUtilBootstrap() { }

    @SubscribeEvent public static void onConstruct(FMLConstructModEvent event) {
        RadUtilRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
