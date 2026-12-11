package com.hbm.port.machine.firebox;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** GUIFirebox with the original {@code gui_heating_oven.png} and the white heater oven title. */
public class HeaterOvenScreen extends FireboxScreen {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/machine/gui_heating_oven.png");

    public HeaterOvenScreen(FireboxMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, TEXTURE);
    }

    @Override protected int titleColor() { return 0xFFFFFF; }
}
