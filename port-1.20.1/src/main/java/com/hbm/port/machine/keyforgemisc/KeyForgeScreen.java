package com.hbm.port.machine.keyforgemisc;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineKeyForge}: the original 176 x 186
 * {@code textures/gui/machine/gui_keyforge.png}, a white title at y 6, the two large info panels
 * of {@code gui_utility.png} at (12, 28) and (12, 44) and their two explanatory tooltips.
 */
public class KeyForgeScreen extends AbstractContainerScreen<KeyForgeMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/machine/gui_keyforge.png");
    private static final ResourceLocation UTILITY = new ResourceLocation("hbm", "textures/gui/gui_utility.png");

    public KeyForgeScreen(KeyForgeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.inventoryLabelY = 92;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 88 - this.font.width(this.title) / 2, 6, 0xFFFFFF, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        graphics.blit(UTILITY, this.leftPos + 12, this.topPos + 28, 8, 0, 16, 16);
        graphics.blit(UTILITY, this.leftPos + 12, this.topPos + 44, 24, 0, 16, 16);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);

        if (this.isHovering(12, 28, 16, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, lines("desc.gui.keyforge.key"), mouseX, mouseY);
            return;
        }
        if (this.isHovering(12, 44, 16, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, lines("desc.gui.keyforge.random"), mouseX, mouseY);
        }
    }

    private static List<Component> lines(String key) {
        List<Component> lines = new ArrayList<>();
        for (String line : Component.translatable(key).getString().split("\n")) lines.add(Component.literal(line));
        return lines;
    }
}
