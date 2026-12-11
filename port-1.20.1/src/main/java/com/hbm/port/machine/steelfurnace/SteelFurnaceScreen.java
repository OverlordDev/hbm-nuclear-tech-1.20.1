package com.hbm.port.machine.steelfurnace;

import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Port of {@code GUIFurnaceSteel}: heat bar, per-lane progress and bonus bars. */
public class SteelFurnaceScreen extends AbstractContainerScreen<SteelFurnaceMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_furnace_steel.png");

    public SteelFurnaceScreen(SteelFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, imageWidth / 2 - font.width(title) / 2, 6, 4210752, false);
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        int heat = menu.heat() * 48 / SteelFurnaceEntity.MAX_HEAT;
        if (heat > 0) graphics.blit(TEXTURE, leftPos + 152, topPos + 67 - heat, 176, 76 - heat, 7, heat);

        for (int i = 0; i < 3; i++) {
            int progress = menu.progress(i) * 69 / SteelFurnaceEntity.PROCESS_TIME;
            if (progress > 0) graphics.blit(TEXTURE, leftPos + 54, topPos + 18 + 18 * i, 176, 18, progress, 5);

            int bonus = menu.bonus(i) * 69 / 100;
            if (bonus > 0) graphics.blit(TEXTURE, leftPos + 54, topPos + 27 + 18 * i, 176, 23, bonus, 5);

            if (menu.wasOn()) graphics.blit(TEXTURE, leftPos + 16, topPos + 16 + 18 * i, 176, 0, 18, 18);
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);

        for (int i = 0; i < 3; i++) {
            if (isHovering(53, 17 + 18 * i, 70, 7, mouseX, mouseY)) {
                graphics.renderTooltip(font, Component.literal(format(menu.progress(i)) + " / " + format(SteelFurnaceEntity.PROCESS_TIME) + "TU"), mouseX, mouseY);
                return;
            }
            if (isHovering(53, 26 + 18 * i, 70, 7, mouseX, mouseY)) {
                graphics.renderTooltip(font, Component.literal("Bonus: " + menu.bonus(i) + "%"), mouseX, mouseY);
                return;
            }
        }

        if (isHovering(151, 18, 9, 50, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.literal(format(menu.heat()) + " / " + format(SteelFurnaceEntity.MAX_HEAT) + "TU"), mouseX, mouseY);
        }
    }

    private static String format(int value) { return String.format(Locale.US, "%,d", value); }
}
