package com.hbm.port.machine.oil;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Bridges the catalytic cracking tower module into the mod event bus without touching
 * {@code HbmPort}: Forge discovers this {@code @Mod.EventBusSubscriber} class and forwards the mod
 * construction event, which is early enough to add the module's {@code DeferredRegister}s before
 * the registry events fire. The integration step can instead call
 * {@link CrackerRegistration#register} from {@code HbmPort} and delete this class.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CrackerModEvents {
    private CrackerModEvents() { }

    @SubscribeEvent
    public static void onConstructMod(FMLConstructModEvent event) {
        CrackerRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
