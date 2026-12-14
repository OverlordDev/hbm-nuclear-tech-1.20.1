package com.hbm.port.machine.ammopress;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Port of {@code GUIAutocrafter}: 176 x 240, the original energy bar and the right-click mode hints. */
public class AutocrafterScreen extends AbstractContainerScreen<AutocrafterMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_autocrafter.png");

    public AutocrafterScreen(AutocrafterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 240;
        inventoryLabelY = 146;
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int height = (int) (menu.power() * 52L / AutocrafterEntity.MAX_POWER);
        if (height > 0) graphics.blit(TEXTURE, leftPos + 17, topPos + 97 - height, 176, 52 - height, 16, height);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (isHovering(17, 45, 16, 52, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.literal(menu.power() + " / " + AutocrafterEntity.MAX_POWER + " HE"), mouseX, mouseY);
        } else if (hoveredSlot != null && hoveredSlot.index < AutocrafterEntity.PREVIEW_SLOT) {
            AutocrafterEntity crafter = menu.crafter();
            if (crafter != null && !hoveredSlot.getItem().isEmpty()) {
                graphics.renderComponentTooltip(font, List.of(
                        Component.literal("Right click to change"),
                        Component.literal(AutocrafterPattern.getLabel(crafter.pattern().mode(hoveredSlot.index)))), mouseX, mouseY);
            }
        } else if (hoveredSlot != null && hoveredSlot.index == AutocrafterEntity.PREVIEW_SLOT && !hoveredSlot.getItem().isEmpty()) {
            graphics.renderComponentTooltip(font, List.of(
                    Component.literal("Right click to change"),
                    Component.literal((menu.recipeIndex() + 1) + " / " + menu.recipeCount())), mouseX, mouseY);
        }
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, imageWidth / 2 - font.width(title) / 2, 6, 4210752, false);
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 4210752, false);
    }
}
