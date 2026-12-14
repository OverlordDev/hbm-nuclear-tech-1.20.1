package com.hbm.port.machine.ammopress;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Mod-bus subscriber that registers the slice during mod construction. {@code HbmPort} is owned by
 * the merge step and is not edited; when the merge adds an explicit
 * {@code AmmoPressRegistration.register(modBus)} call, the guard makes the second call harmless.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class AmmoPressAutoRegistration {
    private AmmoPressAutoRegistration() { }

    @SubscribeEvent public static void onConstruct(FMLConstructModEvent event) {
        AmmoPressRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
