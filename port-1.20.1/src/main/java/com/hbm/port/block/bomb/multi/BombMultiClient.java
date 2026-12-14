package com.hbm.port.block.bomb.multi;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Client-only screen wiring for the multi purpose bomb, called from {@code FMLClientSetupEvent}. */
@OnlyIn(Dist.CLIENT)
final class BombMultiClient {
    private BombMultiClient() { }

    static void registerScreens() {
        MenuScreens.register(BombMultiRegistration.BOMB_MULTI_MENU.get(), BombMultiScreen::new);
    }
}
