package com.hbm.port.missile.assembly;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
final class MissileAssemblyClient {
    private MissileAssemblyClient() { }

    static void registerScreen() {
        MenuScreens.register(MissileAssemblyRegistration.ASSEMBLY_MENU.get(), MissileAssemblyScreen::new);
    }
}
