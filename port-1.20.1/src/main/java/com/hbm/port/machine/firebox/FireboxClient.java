package com.hbm.port.machine.firebox;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
final class FireboxClient {
    private FireboxClient() { }

    static void registerScreen() {
        MenuScreens.register(FireboxRegistration.FIREBOX_MENU.get(),
                (FireboxMenu menu, Inventory inventory, Component title) -> new FireboxScreen(menu, inventory, title));
    }
}
