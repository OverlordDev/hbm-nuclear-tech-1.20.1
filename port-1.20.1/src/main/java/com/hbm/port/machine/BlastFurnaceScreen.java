package com.hbm.port.machine;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class BlastFurnaceScreen extends AbstractContainerScreen<BlastFurnaceMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_blast_furnace.png");
    public BlastFurnaceScreen(BlastFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title); imageHeight = 222; inventoryLabelY = imageHeight - 94;
    }
    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int fuel = Math.max(0, Math.min(26, Math.round(menu.fuel() * 26F / BlastFurnaceProcess.MAX_FUEL)));
        int progress = Math.max(0, Math.min(88 - fuel, Math.round(menu.progress() * (88F - fuel) / 10000F)));
        if (progress > 0) graphics.blit(TEXTURE, leftPos + 62, topPos + 106 - progress - fuel, 176, 102 - progress - fuel, 56, progress);
        if (fuel > 0) graphics.blit(TEXTURE, leftPos + 62, topPos + 106 - fuel, 176, 128 - fuel, 56, fuel);
        if (menu.speed() > 0) graphics.blit(TEXTURE, leftPos + 81, topPos + 64, 176, 0, 14, 14);
        int air = Math.max(0, Math.min(10, menu.air() * 10 / BlastFurnaceProcess.MAX_AIR));
        int flue = Math.max(0, Math.min(10, menu.flue() * 10 / BlastFurnaceProcess.MAX_FLUE));
        if (air > 0) graphics.fill(leftPos + 32, topPos + 85 - air, leftPos + 37, topPos + 85, 0xffaa5555);
        if (flue > 0) graphics.fill(leftPos + 32, topPos + 31 - flue, leftPos + 37, topPos + 31, 0xff555555);
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics); super.render(graphics, mouseX, mouseY, partialTick); renderTooltip(graphics, mouseX, mouseY);
    }
}
