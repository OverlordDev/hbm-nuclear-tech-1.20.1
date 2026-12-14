package com.hbm.port.machine.battery;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Self-registration for this isolated worktree. {@code HbmPort} is merge-owned and is not edited,
 * so the slice registers itself from {@code FMLConstructModEvent} (which fires after mod
 * construction and before the registries fill); the guard in
 * {@link BatteryRegistration#register(net.minecraftforge.eventbus.api.IEventBus)} makes a later
 * explicit call from the merge harmless.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BatteryAutoRegistration {
    private BatteryAutoRegistration() { }

    @SubscribeEvent public static void onConstruct(FMLConstructModEvent event) {
        BatteryRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
