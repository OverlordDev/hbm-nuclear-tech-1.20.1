package com.hbm.port.missile.assembly;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
final class CompactLauncherClient {
    private CompactLauncherClient() { }

    static void registerScreen() {
        MenuScreens.register(CompactLauncherRegistration.COMPACT_LAUNCHER_MENU.get(), CompactLauncherScreen::new);
    }
}
