package com.hbm.port.machine.slopperradiolysis;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Client-only screen wiring of this slice, kept out of the common registration class. */
@OnlyIn(Dist.CLIENT)
final class SlopperRadiolysisClient {
    private SlopperRadiolysisClient() { }

    static void registerScreens() {
        MenuScreens.register(SlopperRadiolysisRegistration.ORE_SLOPPER_MENU.get(), OreSlopperScreen::new);
        MenuScreens.register(SlopperRadiolysisRegistration.RADIOLYSIS_MENU.get(), RadiolysisScreen::new);
    }
}
