package com.hbm.port.machine.turret;

import com.hbm.port.HbmPort;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Bootstraps the turret slice on the mod event bus.
 *
 * <p>Task constraint: {@code HbmPort.java} must not be modified, so the registration cannot be
 * chained from the mod constructor. The forge mod bus is only complete before {@code RegisterEvent}
 * fires, and {@code FMLConstructModEvent} is the last mod-lifecycle event before the registries
 * run, so the turret registration is attached there (the boiler slice uses the same approach).</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class TurretModEvents {

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        TurretRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    private TurretModEvents() { }
}
