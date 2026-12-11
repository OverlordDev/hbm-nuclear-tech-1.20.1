package com.hbm.port.machine.oven;

import com.hbm.port.machine.ashpit.AshpitMenu;
import com.hbm.port.machine.ashpit.AshpitScreen;
import com.hbm.port.machine.firebox.FireboxMenu;
import com.hbm.port.machine.firebox.HeaterOvenMenu;
import com.hbm.port.machine.firebox.HeaterOvenScreen;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
final class OvenClient {
    private OvenClient() { }

    static void registerScreens() {
        // The heater oven screen is a FireboxScreen, i.e. MenuAccess<FireboxMenu>, while its menu
        // type is the HeaterOvenMenu subtype, so the M type parameter has to be FireboxMenu.
        MenuScreens.<FireboxMenu, HeaterOvenScreen>register(OvenRegistration.HEATER_OVEN_MENU.get(),
                (FireboxMenu menu, Inventory inventory, Component title) -> new HeaterOvenScreen(menu, inventory, title));
        MenuScreens.register(OvenRegistration.ASHPIT_MENU.get(),
                (AshpitMenu menu, Inventory inventory, Component title) -> new AshpitScreen(menu, inventory, title));
    }
}
