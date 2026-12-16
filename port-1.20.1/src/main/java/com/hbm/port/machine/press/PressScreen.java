package com.hbm.port.machine.press;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of GUIMachinePress: 176 x 214 {@code textures/gui/processing/gui_press.png}. The speed
 * gauge at (34, 25) is the original {@code GUIElements.drawSmoothGauge} needle (tip 5, back 2,
 * side 1, colour 0x7F0000, progress {@code speed / maxSpeed}); the burn indicator and press
 * head sprites keep their original (26, 36)/(79, 35) positions and tooltips.
 */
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
        this.drawNeedle(graphics, 34, 25, (double) menu.speed() / PressEntity.MAX_SPEED);
    }

    /** Original {@code GUIElements.drawSmoothGauge(guiLeft + 34, guiTop + 25, z, speed / maxSpeed, 5, 2, 1, 0x7f0000)}. */
    private void drawNeedle(GuiGraphics graphics, int centerX, int centerY, double progress) {
        double clamped = Math.max(0D, Math.min(1D, progress));
        double angle = Math.toRadians(-clamped * 270D - 45D);
        for (int step = 1; step <= 5; step++) {
            int x = centerX + (int) Math.round(Math.sin(angle) * step);
            int y = centerY + (int) Math.round(Math.cos(angle) * step);
            graphics.fill(leftPos + x, topPos + y, leftPos + x + 1, topPos + y + 1, 0xFF7F0000);
        }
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
