package com.hbm.port.machine.assembly;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
final class AssemblyClient {
    private AssemblyClient() { }

    static void registerScreen() {
        MenuScreens.register(AssemblyRegistration.ASSEMBLY_MENU.get(), AssemblyScreen::new);
    }
}
