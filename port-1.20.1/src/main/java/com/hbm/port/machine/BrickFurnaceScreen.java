package com.hbm.port.machine;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class BrickFurnaceScreen extends AbstractContainerScreen<BrickFurnaceMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_furnace_brick.png");
    public BrickFurnaceScreen(BrickFurnaceMenu menu, Inventory inventory, Component title) { super(menu, inventory, title); }
    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, imageWidth / 2 - font.width(title) / 2, 6, 0xffffff, false);
        graphics.drawString(font, playerInventoryTitle, 8, imageHeight - 94, 0xffffff, false);
    }
    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (menu.burnTime() > 0 && menu.maxBurnTime() > 0) {
            int burn = menu.burnTime() * 13 / menu.maxBurnTime();
            graphics.blit(TEXTURE, leftPos + 62, topPos + 54 + 12 - burn, 176, 12 - burn, 14, burn + 1);
            int progress = menu.progress() * 24 / 200;
            graphics.blit(TEXTURE, leftPos + 85, topPos + 34, 176, 14, progress + 1, 16);
        }
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
