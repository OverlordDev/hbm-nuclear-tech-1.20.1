package com.hbm.port.machine.keyforgemisc;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client-only screen registration, chained from {@link KeyForgeMiscRegistration}. */
public final class KeyForgeMiscClient {
    private KeyForgeMiscClient() { }

    public static void registerScreens() {
        MenuScreens.register(KeyForgeMiscRegistration.MACHINE_KEYFORGE_MENU.get(), KeyForgeScreen::new);
        MenuScreens.register(KeyForgeMiscRegistration.MACHINE_MICROWAVE_MENU.get(), MicrowaveScreen::new);
        MenuScreens.register(KeyForgeMiscRegistration.MACHINE_RTG_MENU.get(), RtgScreen::new);
    }
}
