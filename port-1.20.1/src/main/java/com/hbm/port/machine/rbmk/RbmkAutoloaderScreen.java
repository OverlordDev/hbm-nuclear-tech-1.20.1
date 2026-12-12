package com.hbm.port.machine.rbmk;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code GUIRBMKAutoloader}: 176 x 182, the minus button at (74, 36, 12, 12), the plus
 * button at (90, 36, 12, 12) and the green cycle percentage at the top centre.
 */
public class RbmkAutoloaderScreen extends AbstractContainerScreen<RbmkAutoloaderMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/machine/gui_autoloader.png");

    public RbmkAutoloaderScreen(RbmkAutoloaderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 182;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 0xFFFFFF, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
        String percent = this.menu.cycle() + "%";
        graphics.drawString(this.font, percent, this.imageWidth / 2 - this.font.width(percent) / 2, 23, 0x00FF00, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.minecraft != null && this.minecraft.gameMode != null) {
            if (mouseX >= this.leftPos + 74 && mouseX < this.leftPos + 86 && mouseY >= this.topPos + 36 && mouseY < this.topPos + 48) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, RbmkAutoloaderMenu.BUTTON_MINUS);
                return true;
            }
            if (mouseX >= this.leftPos + 90 && mouseX < this.leftPos + 102 && mouseY >= this.topPos + 36 && mouseY < this.topPos + 48) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, RbmkAutoloaderMenu.BUTTON_PLUS);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
