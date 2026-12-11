package com.hbm.port.machine.oil;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only menu screen wiring for the liquefactor and the solidifier. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class LiquefactorClientSetup {
    private LiquefactorClientSetup() { }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(LiquefactorRegistration.MACHINE_LIQUEFACTOR_MENU.get(), LiquefactorScreen::new);
            MenuScreens.register(LiquefactorRegistration.MACHINE_SOLIDIFIER_MENU.get(), SolidifierScreen::new);
        });
    }
}
