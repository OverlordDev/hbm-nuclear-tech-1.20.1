package com.hbm.port.machine.storage;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client-side screen registration for the barrel, wired from {@link BarrelRegistration}. */
public final class BarrelClient {
    private BarrelClient() { }

    public static void registerScreen() {
        MenuScreens.register(BarrelRegistration.BARREL_MENU.get(), BarrelScreen::new);
    }
}
