package com.hbm.port.block.bomb.nuke;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
final class NukeBomb2Client {
    private NukeBomb2Client() { }

    static void registerScreens() {
        MenuScreens.<NukeBomb2Menu, NukeBomb2Screen>register(NukeBomb2Registration.MENU_CUSTOM.get(),
                (menu, inventory, title) -> new NukeBomb2Screen(menu, inventory, title,
                        NukeBomb2Kind.CUSTOM));
        MenuScreens.<NukeBomb2Menu, NukeBomb2Screen>register(NukeBomb2Registration.MENU_FLEIJA.get(),
                (menu, inventory, title) -> new NukeBomb2Screen(menu, inventory, title,
                        NukeBomb2Kind.FLEIJA));
        MenuScreens.<NukeBomb2Menu, NukeBomb2Screen>register(NukeBomb2Registration.MENU_TSAR.get(),
                (menu, inventory, title) -> new NukeBomb2Screen(menu, inventory, title,
                        NukeBomb2Kind.TSAR));
        MenuScreens.<NukeBomb2Menu, NukeBomb2Screen>register(NukeBomb2Registration.MENU_PROTOTYPE.get(),
                (menu, inventory, title) -> new NukeBomb2Screen(menu, inventory, title,
                        NukeBomb2Kind.PROTOTYPE));
        MenuScreens.<NukeBomb2Menu, NukeBomb2Screen>register(NukeBomb2Registration.MENU_SOLINIUM.get(),
                (menu, inventory, title) -> new NukeBomb2Screen(menu, inventory, title,
                        NukeBomb2Kind.SOLINIUM));
        MenuScreens.<NukeBomb2Menu, NukeBomb2Screen>register(NukeBomb2Registration.MENU_N2.get(),
                (menu, inventory, title) -> new NukeBomb2Screen(menu, inventory, title,
                        NukeBomb2Kind.N2));
        MenuScreens.<NukeBomb2Menu, NukeBomb2Screen>register(NukeBomb2Registration.MENU_BALEFIRE.get(),
                (menu, inventory, title) -> new NukeBomb2Screen(menu, inventory, title,
                        NukeBomb2Kind.BALEFIRE));
    }
}
