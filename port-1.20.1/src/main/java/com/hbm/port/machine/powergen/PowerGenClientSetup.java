package com.hbm.port.machine.powergen;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only menu screen wiring for the combustion engine and the turbofan. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PowerGenClientSetup {
    private PowerGenClientSetup() { }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(PowerGenRegistration.MACHINE_COMBUSTION_ENGINE_MENU.get(), CombustionEngineScreen::new);
            MenuScreens.register(PowerGenRegistration.MACHINE_TURBOFAN_MENU.get(), TurbofanScreen::new);
        });
    }
}
