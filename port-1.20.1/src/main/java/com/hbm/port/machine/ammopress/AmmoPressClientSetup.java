package com.hbm.port.machine.ammopress;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only screen wiring for the ammo press and the autocrafter. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AmmoPressClientSetup {
    private AmmoPressClientSetup() { }

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(AmmoPressRegistration.AMMO_PRESS_MENU.get(), AmmoPressScreen::new);
            MenuScreens.register(AmmoPressRegistration.AUTOCRAFTER_MENU.get(), AutocrafterScreen::new);
        });
    }
}
