package com.hbm.port.machine.firebox;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
final class FireboxClient {
    private FireboxClient() { }

    static void registerScreen() {
        MenuScreens.register(FireboxRegistration.FIREBOX_MENU.get(), FireboxScreen::new);
    }
}
