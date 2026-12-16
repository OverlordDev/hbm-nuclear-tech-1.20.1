package com.hbm.port.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code GuiInfoContainer.drawInfoPanel}: the twelve info icons of
 * {@code textures/gui/gui_utility.png} (already present byte-identically in the port). The UV
 * rectangles are the original switch table.
 */
public final class GuiInfoPanels {
    private static final ResourceLocation UTILITY = new ResourceLocation("hbm", "textures/gui/gui_utility.png");

    private GuiInfoPanels() { }

    /** {@code drawInfoPanel(x, y, width, height, type)}; types 0..11 as in the original. */
    public static void draw(GuiGraphics graphics, int x, int y, int type) {
        switch (type) {
            case 0 -> graphics.blit(UTILITY, x, y, 0, 0, 8, 8);       // Small blue I
            case 1 -> graphics.blit(UTILITY, x, y, 0, 8, 8, 8);       // Small green I
            case 2 -> graphics.blit(UTILITY, x, y, 8, 0, 16, 16);     // Large blue I
            case 3 -> graphics.blit(UTILITY, x, y, 24, 0, 16, 16);    // Large green I
            case 4 -> graphics.blit(UTILITY, x, y, 0, 16, 8, 8);      // Small red !
            case 5 -> graphics.blit(UTILITY, x, y, 0, 24, 8, 8);      // Small yellow !
            case 6 -> graphics.blit(UTILITY, x, y, 8, 16, 16, 16);    // Large red !
            case 7 -> graphics.blit(UTILITY, x, y, 24, 16, 16, 16);   // Large yellow !
            case 8 -> graphics.blit(UTILITY, x, y, 0, 32, 8, 8);      // Small blue *
            case 9 -> graphics.blit(UTILITY, x, y, 0, 40, 8, 8);      // Small grey *
            case 10 -> graphics.blit(UTILITY, x, y, 8, 32, 16, 16);   // Large blue *
            case 11 -> graphics.blit(UTILITY, x, y, 24, 32, 16, 16);  // Large grey *
            default -> { }
        }
    }
}
