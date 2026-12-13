package com.hbm.port.machine.pyrocoker;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only menu screen wiring for the pyro oven and the coker. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PyroCokerClientSetup {
    private PyroCokerClientSetup() { }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(PyroCokerRegistration.MACHINE_PYROOVEN_MENU.get(), PyroOvenScreen::new);
            MenuScreens.register(PyroCokerRegistration.MACHINE_COKER_MENU.get(), CokerScreen::new);
        });
    }
}
