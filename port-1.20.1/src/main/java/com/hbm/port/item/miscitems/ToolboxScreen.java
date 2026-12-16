package com.hbm.port.item.miscitems;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Port of {@code GUIToolBox}: original {@code gui_toolbox.png}, size 176 x 211, labels at 37 and 117. */
public class ToolboxScreen extends AbstractContainerScreen<ToolboxMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/gui_toolbox.png");

    public ToolboxScreen(ToolboxMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 211;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ToolboxInventory inventory = this.menu.inventory();
        Component name = inventory.hasCustomName() ? inventory.target.getHoverName()
                : Component.translatable("container.toolBox");
        graphics.drawString(this.font, name, this.imageWidth / 2 - this.font.width(name) / 2, 37, 4210752, false);
        graphics.drawString(this.font, Component.translatable("container.inventory"), 8,
                this.imageHeight - 96 + 2, 4210752, false);
    }
}
