package com.hbm.port.machine.deuterium;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Client-only screen wiring of this slice, kept out of the common registration class. */
@OnlyIn(Dist.CLIENT)
final class DeuteriumClientSetup {
    private DeuteriumClientSetup() { }

    static void registerScreens() {
        MenuScreens.register(DeuteriumRegistration.BIGASSTANK_MENU.get(), BigAssTankScreen::new);
    }
}
