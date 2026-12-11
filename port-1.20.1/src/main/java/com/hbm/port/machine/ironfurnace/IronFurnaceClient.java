package com.hbm.port.machine.ironfurnace;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
final class IronFurnaceClient {
    private IronFurnaceClient() { }

    static void registerScreen() {
        MenuScreens.register(IronFurnaceRegistration.IRON_FURNACE_MENU.get(), IronFurnaceScreen::new);
    }
}
