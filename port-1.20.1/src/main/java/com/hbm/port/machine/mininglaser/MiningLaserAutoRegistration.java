package com.hbm.port.machine.mininglaser;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Self-registration of the mining laser slice. {@code HbmPort} is owned by the merge step and is
 * not edited, so the slice registers itself from {@code FMLConstructModEvent}, which fires during
 * mod construction and before the registry events. {@link MiningLaserRegistration#register} keeps
 * a guard, so an explicit call from {@code HbmPort} later is a no-op.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MiningLaserAutoRegistration {
    private MiningLaserAutoRegistration() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        MiningLaserRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
