package com.hbm.port.block.bomb.nuke;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
final class NukeBombClient {
    private NukeBombClient() { }

    static void registerScreens() {
        MenuScreens.<NukeBombMenu, NukeBombScreen>register(NukeBombRegistration.MENU_GADGET.get(),
                (menu, inventory, title) -> new NukeBombScreen(menu, inventory, title, NukeBombKind.GADGET));
        MenuScreens.<NukeBombMenu, NukeBombScreen>register(NukeBombRegistration.MENU_BOY.get(),
                (menu, inventory, title) -> new NukeBombScreen(menu, inventory, title, NukeBombKind.BOY));
        MenuScreens.<NukeBombMenu, NukeBombScreen>register(NukeBombRegistration.MENU_MAN.get(),
                (menu, inventory, title) -> new NukeBombScreen(menu, inventory, title, NukeBombKind.MAN));
        MenuScreens.<NukeBombMenu, NukeBombScreen>register(NukeBombRegistration.MENU_MIKE.get(),
                (menu, inventory, title) -> new NukeBombScreen(menu, inventory, title, NukeBombKind.MIKE));
    }
}
