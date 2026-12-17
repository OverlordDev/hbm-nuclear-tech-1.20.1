package com.hbm.port.item.ammobag;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** {@code GUIAmmoBag} / {@code GUICasingBag}: original panels, white title at y 6, inventory label 98 above the bottom. */
public class BagScreen extends net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<BagMenu> {
    private static final ResourceLocation AMMO = new ResourceLocation("hbm", "textures/gui/gui_ammo_bag.png");
    private static final ResourceLocation CASING = new ResourceLocation("hbm", "textures/gui/gui_casing_bag.png");

    public BagScreen(BagMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = menu.imageHeight();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partial);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        graphics.blit(this.menu.ammo ? AMMO : CASING, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        Component name = this.menu.bag.hasCustomName() ? this.menu.bag.box.getHoverName() : this.title;
        graphics.drawString(this.font, name, this.imageWidth / 2 - this.font.width(name) / 2, 6, 0xFFFFFF, false);
        graphics.drawString(this.font, Component.translatable("container.inventory"), 8, this.imageHeight - 98, 4210752, false);
    }
}
