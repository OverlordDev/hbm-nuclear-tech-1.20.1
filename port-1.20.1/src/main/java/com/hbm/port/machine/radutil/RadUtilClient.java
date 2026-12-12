package com.hbm.port.machine.radutil;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client-only screen registration, chained from {@link RadUtilRegistration}. */
public final class RadUtilClient {
    private RadUtilClient() { }

    public static void registerScreen() {
        MenuScreens.register(RadUtilRegistration.RADGEN_MENU.get(), RadGenScreen::new);
    }
}
