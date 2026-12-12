package com.hbm.port.machine.radutil;

import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineRadGen}: the original 176 x 184
 * {@code textures/gui/reactors/gui_radgen.png}, twelve 44-pixel progress bars at
 * (66, 19 + index * 5) and the 48 x 4 power bar at (64, 83).
 */
public class RadGenScreen extends AbstractContainerScreen<RadGenMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/reactors/gui_radgen.png");

    public RadGenScreen(RadGenMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 184;
        this.inventoryLabelY = 90;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 88 - font.width(title) / 2, 6, 4210752, false);
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        for (int i = 0; i < RadGenEntity.INPUT_SLOTS; i++) {
            int max = menu.maxProgress(i);
            if (max <= 0) continue;
            int width = menu.progress(i) * 44 / max;
            if (width > 0) graphics.blit(TEXTURE, leftPos + 66, topPos + 19 + i * 5, 176, 0, width, 3);
        }

        int power = (int) (menu.power() * 48L / RadGenEntity.MAX_POWER);
        if (power > 0) graphics.blit(TEXTURE, leftPos + 64, topPos + 83, 176, 3, power, 4);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);

        if (isHovering(64, 83, 48, 4, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.literal(format(menu.power()) + " / " + format((int) RadGenEntity.MAX_POWER) + " HE"), mouseX, mouseY);
            return;
        }
        for (int i = 0; i < RadGenEntity.INPUT_SLOTS; i++) {
            int max = menu.maxProgress(i);
            if (max <= 0 || !isHovering(65, 18 + i * 5, 46, 5, mouseX, mouseY)) continue;
            int remaining = max - menu.progress(i);
            graphics.renderTooltip(font, Component.literal("Slot " + (i + 1) + ": " + menu.production(i) + " HE/t for "
                    + remaining + " ticks (" + (remaining * 100 / max) + "%)"), mouseX, mouseY);
            return;
        }
    }

    private static String format(int value) { return String.format(Locale.US, "%,d", value); }
}
