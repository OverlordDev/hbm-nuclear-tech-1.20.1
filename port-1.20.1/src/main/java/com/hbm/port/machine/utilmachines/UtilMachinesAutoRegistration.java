package com.hbm.port.machine.utilmachines;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Wires the utility-machine slice into the mod bus without editing {@code HbmPort}.
 *
 * <p>{@code FMLConstructModEvent} fires after the mod instance is constructed and before the
 * registry events, which is exactly where {@code HbmPort}'s own {@code register(modBus)} calls run,
 * so the deferred registers of this slice are registered in time. The {@code registered} guard in
 * {@link UtilMachinesRegistration#register(net.minecraftforge.eventbus.api.IEventBus)} makes an
 * additional explicit call from the merge a no-op.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class UtilMachinesAutoRegistration {
    private UtilMachinesAutoRegistration() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        UtilMachinesRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
