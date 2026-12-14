package com.hbm.port.block.crane;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code GUICraneExtractor}: 212 x 185 {@code gui_crane_ejector.png}, the 18 x 18 maximum
 * ejection button at (187, 34) and the black/whitelist toggle at (128, 30).
 */
public class CraneExtractorScreen extends AbstractContainerScreen<CraneExtractorMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/storage/gui_crane_ejector.png");

    public CraneExtractorScreen(CraneExtractorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 212;
        this.imageHeight = 185;
        this.inventoryLabelX = 26;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        if (this.menu.maxEject()) graphics.blit(TEXTURE, this.leftPos + 187, this.topPos + 34, 212, 0, 18, 18);
        graphics.blit(TEXTURE, this.leftPos + 139, this.topPos + (this.menu.whitelist() ? 33 : 47), 212, 18, 3, 6);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (this.isHovering(187, 34, 18, 18, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal("Only take maximum possible: "
                    + (this.menu.maxEject() ? "ON" : "OFF"))), mouseX, mouseY);
        } else if (this.isHovering(128, 30, 14, 26, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.literal("Filter mode: "
                    + (this.menu.whitelist() ? "WHITELIST" : "BLACKLIST"))), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.minecraft != null && this.minecraft.gameMode != null) {
            double x = mouseX - this.leftPos;
            double y = mouseY - this.topPos;
            if (x >= 187 && x < 205 && y >= 34 && y < 52) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 1);
                return true;
            }
            if (x >= 128 && x < 142 && y >= 30 && y < 56) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
