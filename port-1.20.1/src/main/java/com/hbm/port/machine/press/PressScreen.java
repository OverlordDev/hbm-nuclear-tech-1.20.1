package com.hbm.port.machine.press;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Port of GUIMachinePress. The smooth needle gauge is approximated with a simple bar. */
public class PressScreen extends AbstractContainerScreen<PressMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_press.png");

    public PressScreen(PressMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 214;
        inventoryLabelY = imageHeight - 94;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, imageWidth / 2 - font.width(title) / 2, 5, 0xffffff, false);
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (menu.burnTime() >= 20) graphics.blit(TEXTURE, leftPos + 26, topPos + 36, 0, 214, 14, 14);
        int progress = (int) (menu.renderPress() * 16.0D / PressEntity.MAX_PRESS);
        if (progress > 0) graphics.blit(TEXTURE, leftPos + 79, topPos + 35, 15, 214, 18, progress);
        int gauge = Math.max(0, Math.min(10, menu.speed() * 10 / PressEntity.MAX_SPEED));
        if (gauge > 0) graphics.fill(leftPos + 29, topPos + 29, leftPos + 29 + gauge, topPos + 31, 0xff7f0000);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (isHovering(25, 16, 18, 18, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.literal((menu.speed() * 100 / PressEntity.MAX_SPEED) + "%"), mouseX, mouseY);
        } else if (isHovering(25, 34, 18, 18, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.literal((menu.burnTime() / 200) + " operations left"), mouseX, mouseY);
        }
        renderTooltip(graphics, mouseX, mouseY);
    }
}
