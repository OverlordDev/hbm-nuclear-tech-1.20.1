package com.hbm.port.machine.industrial;

import com.hbm.port.HbmPort;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;

/**
 * Automatic mod-bus wiring for the slice, because {@code HbmPort} is merge-owned and is not
 * edited by this task. The handlers feed the same guarded registration path as
 * {@link IndustrialRegistration#register(net.minecraftforge.eventbus.api.IEventBus)}; when the
 * merge adds the explicit call, every later event is a no-op and no id is registered twice.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class IndustrialAutoRegistration {
    private IndustrialAutoRegistration() { }

    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        IndustrialRegistration.onRegister(event);
    }

    @SubscribeEvent
    public static void onCreative(BuildCreativeModeTabContentsEvent event) {
        IndustrialRegistration.addCreativeItems(event);
    }
}
