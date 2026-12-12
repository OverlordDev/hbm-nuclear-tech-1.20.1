package com.hbm.port.machine.rbmk;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Delivers the mod event bus to {@link RbmkRegistration} without editing {@code HbmPort}.
 * Forge injects this automatic subscriber while the mod container is constructed, so by the
 * time {@link FMLConstructModEvent} fires the active container (and therefore the mod bus) is
 * the HBM one. The registration guard tolerates the merge-time explicit call.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class RbmkRegistrationHook {
    private RbmkRegistrationHook() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        RbmkRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
