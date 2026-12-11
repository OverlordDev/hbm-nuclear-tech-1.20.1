package com.hbm.port.machine.woodburner;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
final class WoodBurnerClient {
    private WoodBurnerClient() { }

    static void registerScreen() {
        MenuScreens.register(WoodBurnerRegistration.WOOD_BURNER_MENU.get(), WoodBurnerScreen::new);
    }
}
