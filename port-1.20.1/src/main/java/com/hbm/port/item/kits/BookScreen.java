package com.hbm.port.item.kits;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Port of {@code GUIBook}: 176 x 166, texture {@code textures/gui/processing/gui_book.png}. */
public class BookScreen extends AbstractContainerScreen<BookMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(HbmPort.MOD_ID, "textures/gui/processing/gui_book.png");

    public BookScreen(BookMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        if (this.menu.hasResult()) {
            graphics.blit(TEXTURE, this.leftPos + 29, this.topPos + 16, 176, 0, 54, 54);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, "Extended 4-Slot Crafting", 28, 6, 4210752, false);
        graphics.drawString(this.font, "Standard Inventory", 8, this.imageHeight - 96 + 2, 4210752, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
