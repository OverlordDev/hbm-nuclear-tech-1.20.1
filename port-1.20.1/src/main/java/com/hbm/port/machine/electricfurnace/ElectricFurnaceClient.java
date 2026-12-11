package com.hbm.port.machine.electricfurnace;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
final class ElectricFurnaceClient {
    private ElectricFurnaceClient() { }

    static void registerScreen() {
        MenuScreens.register(ElectricFurnaceRegistration.ELECTRIC_FURNACE_MENU.get(), ElectricFurnaceScreen::new);
    }
}
