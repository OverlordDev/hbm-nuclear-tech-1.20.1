package com.hbm.port.machine.gascent;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Self-registration of the gas centrifuge module. {@code HbmPort} must not be edited by this
 * slice, so the deferred registers are attached to the mod bus right after this mod's instance is
 * constructed, which is before {@code RegisterEvent} fills the registries.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class GasCentModEvents {
    private GasCentModEvents() { }

    @SubscribeEvent
    public static void construct(FMLConstructModEvent event) {
        GasCentRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
