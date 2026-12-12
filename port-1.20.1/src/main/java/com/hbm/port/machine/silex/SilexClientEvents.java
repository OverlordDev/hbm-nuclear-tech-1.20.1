package com.hbm.port.machine.silex;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.fel.FelScreen;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client screen registration for the FEL and SILEX menus; never loaded on a dedicated server. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SilexClientEvents {
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(SilexRegistration.MACHINE_FEL_MENU.get(), FelScreen::new);
            MenuScreens.register(SilexRegistration.MACHINE_SILEX_MENU.get(), SilexScreen::new);
        });
    }

    private SilexClientEvents() { }
}
