package com.hbm.port.machine.rbmk;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only screen binding for the stage 2b RBMK auxiliary GUIs. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RbmkAuxClient {
    private RbmkAuxClient() { }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(RbmkAuxRegistration.RBMK_BOILER_MENU.get(), RbmkBoilerScreen::new);
            MenuScreens.register(RbmkAuxRegistration.RBMK_HEATER_MENU.get(), RbmkHeaterScreen::new);
            MenuScreens.register(RbmkAuxRegistration.RBMK_OUTGASSER_MENU.get(), RbmkOutgasserScreen::new);
            MenuScreens.register(RbmkAuxRegistration.RBMK_STORAGE_MENU.get(), RbmkStorageScreen::new);
            MenuScreens.register(RbmkAuxRegistration.RBMK_AUTOLOADER_MENU.get(), RbmkAutoloaderScreen::new);
        });
    }
}
