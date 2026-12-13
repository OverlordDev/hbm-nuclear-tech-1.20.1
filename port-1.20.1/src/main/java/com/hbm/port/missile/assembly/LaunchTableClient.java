package com.hbm.port.missile.assembly;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
final class LaunchTableClient {
    private LaunchTableClient() { }

    static void registerScreen() {
        MenuScreens.register(LaunchTableRegistration.LAUNCH_TABLE_MENU.get(), LaunchTableScreen::new);
    }
}
