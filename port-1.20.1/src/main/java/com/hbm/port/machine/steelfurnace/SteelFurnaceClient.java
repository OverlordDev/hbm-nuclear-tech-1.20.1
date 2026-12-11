package com.hbm.port.machine.steelfurnace;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
final class SteelFurnaceClient {
    private SteelFurnaceClient() { }

    static void registerScreen() {
        MenuScreens.register(SteelFurnaceRegistration.STEEL_FURNACE_MENU.get(), SteelFurnaceScreen::new);
    }
}
