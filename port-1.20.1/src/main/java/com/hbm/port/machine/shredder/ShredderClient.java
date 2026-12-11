package com.hbm.port.machine.shredder;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
final class ShredderClient {
    private ShredderClient() { }

    static void registerScreen() {
        MenuScreens.register(ShredderRegistration.SHREDDER_MENU.get(), ShredderScreen::new);
    }
}
