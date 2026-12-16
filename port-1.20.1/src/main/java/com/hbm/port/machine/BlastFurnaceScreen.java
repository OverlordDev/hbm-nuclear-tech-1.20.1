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
        drawNeedle(graphics, 34, 80, (double) menu.air() / BlastFurnaceProcess.MAX_AIR);
        drawNeedle(graphics, 34, 26, (double) menu.flue() / BlastFurnaceProcess.MAX_FLUE);
    }
    /** The original {@code GUIElements.drawSmoothGauge} needle (tip 5, back 2, side 1). */
    private void drawNeedle(GuiGraphics graphics, int centerX, int centerY, double progress) {
        double clamped = Math.max(0D, Math.min(1D, progress));
        double angle = Math.toRadians(-clamped * 270D - 45D);
        for (int step = 1; step <= 5; step++) {
            int x = centerX + (int) Math.round(Math.sin(angle) * step);
            int y = centerY + (int) Math.round(Math.cos(angle) * step);
            graphics.fill(leftPos + x, topPos + y, leftPos + x + 1, topPos + y + 1, 0xFF800000);
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics); super.render(graphics, mouseX, mouseY, partialTick); renderTooltip(graphics, mouseX, mouseY);
    }
}
