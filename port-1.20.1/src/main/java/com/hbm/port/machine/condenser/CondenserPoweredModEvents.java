package com.hbm.port.machine.condenser;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Bridges the powered condenser module into the mod event bus without touching {@code HbmPort}:
 * Forge discovers this {@code @Mod.EventBusSubscriber} class and forwards the mod construction
 * event, which is early enough to add the module's {@code DeferredRegister}s before the registry
 * events fire.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CondenserPoweredModEvents {
    private CondenserPoweredModEvents() { }

    @SubscribeEvent
    public static void onConstructMod(FMLConstructModEvent event) {
        CondenserPoweredRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
