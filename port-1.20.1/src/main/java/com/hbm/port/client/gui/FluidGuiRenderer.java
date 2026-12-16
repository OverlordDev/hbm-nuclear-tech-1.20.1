package com.hbm.port.client.gui;

import com.hbm.port.api.fluid.HbmFluid;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Client half of the 1.7.10 fluid atlas: draws a tank gauge with the fluid's own 16 x 16 tile
 * ({@code textures/gui/fluids/<name>.png}, copied byte-identically from the 1.7.10 assets) instead
 * of a flat colour fill, following {@code FluidTank.renderTank} in both orientations.
 */
public final class FluidGuiRenderer {
    private FluidGuiRenderer() { }

    /** Vertical gauge: {@code (x, y)} is the gauge's top-left, {@code height} its full height. */
    public static void drawVerticalTank(GuiGraphics graphics, HbmFluid fluid, long fill, long maxFill,
            int x, int y, int width, int height) {
        int filled = FluidAtlas.fillPixels(fill, maxFill, height);
        if (filled <= 0 || fluid == null) return;
        ResourceLocation texture = FluidAtlas.texture(fluid);
        for (FluidAtlas.Tile tile : FluidAtlas.verticalTiles(width, height, filled)) {
            graphics.blit(texture, x + tile.dstX(), y + tile.dstY(), tile.srcU(), tile.srcV(),
                    tile.width(), tile.height(), FluidAtlas.TILE, FluidAtlas.TILE);
        }
    }

    /** Horizontal gauge (original orientation 1): filled from the left edge. */
    public static void drawHorizontalTank(GuiGraphics graphics, HbmFluid fluid, long fill, long maxFill,
            int x, int y, int width, int height) {
        int filled = FluidAtlas.fillPixels(fill, maxFill, width);
        if (filled <= 0 || fluid == null) return;
        ResourceLocation texture = FluidAtlas.texture(fluid);
        for (FluidAtlas.Tile tile : FluidAtlas.horizontalTiles(width, height, filled)) {
            graphics.blit(texture, x + tile.dstX(), y + tile.dstY(), tile.srcU(), tile.srcV(),
                    tile.width(), tile.height(), FluidAtlas.TILE, FluidAtlas.TILE);
        }
    }

    /**
     * The original {@code FluidTank.renderTankInfo} lines: localized fluid name, then
     * {@code fill/maxmB}, plus the two pressure lines for pressurized tanks. The original blinked
     * the second pressure line between red and dark red; the port keeps it red.
     */
    public static List<Component> tankInfoLines(HbmFluid fluid, long fill, long maxFill, int pressure) {
        java.util.List<Component> lines = new java.util.ArrayList<>();
        lines.add(Component.translatable(fluid.getUnlocalizedName()));
        lines.add(Component.literal(fill + "/" + maxFill + "mB"));
        if (pressure != 0) {
            lines.add(Component.literal("Pressure: " + pressure + " PU").withStyle(ChatFormatting.RED));
            lines.add(Component.literal("Pressurized, use compressor!").withStyle(ChatFormatting.DARK_RED));
        }
        return lines;
    }
}
