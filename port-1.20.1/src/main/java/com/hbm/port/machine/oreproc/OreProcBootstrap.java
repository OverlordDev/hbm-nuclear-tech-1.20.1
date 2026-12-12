package com.hbm.port.machine.oreproc;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Slice-local bootstrap: {@code HbmPort} is not edited by this slice, so the ore-processing
 * registration is attached to the mod event bus from the mod construction event. This runs after
 * all mod constructors and before any registry event, so the deferred registers are in place when
 * Forge freezes the registries. The merge step can also call {@link OreProcRegistration#register}
 * directly; the guard makes that a no-op.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class OreProcBootstrap {
    private OreProcBootstrap() { }

    @SubscribeEvent public static void onConstruct(FMLConstructModEvent event) {
        OreProcRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
