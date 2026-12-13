package com.hbm.port.machine.assemblyfactory;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Slice-local self-registration. {@code HbmPort} is not edited by this slice, so the class
 * subscribes to {@code FMLConstructModEvent} (which fires after mod construction and before the
 * registry events) and calls {@link AssemblyFactoryRegistration#register(net.minecraftforge.eventbus.api.IEventBus)}.
 * The merge step can also call {@code AssemblyFactoryRegistration.register(modBus)} directly; the
 * guard makes the second call a no-op.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class AssemblyFactoryAutoRegistration {
    private AssemblyFactoryAutoRegistration() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        AssemblyFactoryRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
