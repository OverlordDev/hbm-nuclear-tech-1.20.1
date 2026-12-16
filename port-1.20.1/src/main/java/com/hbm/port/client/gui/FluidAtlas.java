package com.hbm.port.client.gui;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Gaseous;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Plasma;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.resources.ResourceLocation;

/**
 * Pure data half of the ported 1.7.10 fluid GUI atlas.
 *
 * <p>The original {@code FluidType} builds its GUI texture as
 * {@code textures/gui/fluids/<lower-case name>.png} (a single 16 x 16 tile per fluid) and
 * {@code FluidTank.renderTank} draws that tile, tinted by {@code FluidType.getTint()} (white for
 * every built-in fluid), repeated to fill the gauge: vertically the filled height is
 * {@code fluid * height / maxFluid} pixels measured from the bottom, horizontally (orientation 1)
 * the filled width is {@code fluid * width / maxFluid} measured from the left with the U axis
 * reversed. Gases and plasmas use exactly the same path; only their tile differs.</p>
 *
 * <p>This class carries the texture/tint/fill/tile arithmetic with no client rendering so it can be
 * verified on the dedicated server; {@link FluidGuiRenderer} turns the tiles into blits.</p>
 */
public final class FluidAtlas {
    /** Original {@code FluidType} texture folder. */
    public static final String TEXTURE_FOLDER = "textures/gui/fluids/";
    /** Edge of one fluid tile in the original atlas. */
    public static final int TILE = 16;
    /** {@code FluidType.guiTint} default; every port built-in fluid keeps it. */
    public static final int DEFAULT_TINT = 0xFFFFFF;

    private FluidAtlas() { }

    /** {@code FluidType.getTexture()}: {@code hbm:textures/gui/fluids/<name>.png}, lower-cased. */
    public static ResourceLocation texture(HbmFluid fluid) {
        return new ResourceLocation("hbm", TEXTURE_FOLDER + fluid.getName().toLowerCase(Locale.ROOT) + ".png");
    }

    public static ResourceLocation texture(String fluidName) {
        return new ResourceLocation("hbm", TEXTURE_FOLDER + fluidName.toLowerCase(Locale.ROOT) + ".png");
    }

    /** {@code FluidType.getTint()}: white for every built-in fluid (custom fluids are not ported). */
    public static int tint(HbmFluid fluid) {
        return DEFAULT_TINT;
    }

    /** True for {@code FT_Gaseous} fluids; they render through the same atlas tile. */
    public static boolean isGas(HbmFluid fluid) {
        return fluid.hasTrait(FT_Gaseous.class);
    }

    /** True for {@code FT_Plasma} fluids; they render through the same atlas tile. */
    public static boolean isPlasma(HbmFluid fluid) {
        return fluid.hasTrait(FT_Plasma.class);
    }

    /**
     * Original fill pixels: {@code (fluid * extent) / maxFluid} in integer arithmetic, clamped to
     * the gauge. The original used {@code int} multiplication; the port uses {@code long} so very
     * large tanks (1,000,000,000 mB) do not overflow, which agrees with the original for every
     * value where the original did not overflow.
     */
    public static int fillPixels(long fill, long maxFill, int extent) {
        if (maxFill <= 0L || extent <= 0) return 0;
        long clamped = Math.max(0L, Math.min(maxFill, fill));
        return (int) (clamped * extent / maxFill);
    }

    /** One blit of the fluid tile inside a gauge, relative to the gauge's top-left corner. */
    public record Tile(int dstX, int dstY, int srcU, int srcV, int width, int height) { }

    /**
     * Vertical gauge tiles (orientation 0): the bottom {@code filled} pixels, tiled upward with the
     * 16 px tile repeated. The bottom row uses the tile's bottom {@code rowH} pixels (the original
     * quad ran from {@code V = 1 - filled/16} to {@code V = 1}); later rows repeat the whole tile,
     * and a partial top row again uses the tile's bottom pixels.
     */
    public static List<Tile> verticalTiles(int width, int height, int filled) {
        List<Tile> tiles = new ArrayList<>();
        int remaining = Math.max(0, Math.min(height, filled));
        int bottom = height;
        while (remaining > 0) {
            int rowH = Math.min(TILE, remaining);
            int remW = width;
            int dstX = 0;
            while (remW > 0) {
                int w = Math.min(TILE, remW);
                tiles.add(new Tile(dstX, bottom - rowH, dstX % TILE, TILE - rowH, w, rowH));
                dstX += w;
                remW -= w;
            }
            bottom -= rowH;
            remaining -= rowH;
        }
        return tiles;
    }

    /**
     * Horizontal gauge tiles (orientation 1): the left {@code filled} pixels across the full
     * height. The original reversed the U axis ({@code minU = 1} at the left edge), so every tile
     * column is drawn mirrored and a partial column shows the tile's right-hand pixels; rows repeat
     * the tile from the top.
     */
    public static List<Tile> horizontalTiles(int width, int height, int filled) {
        List<Tile> tiles = new ArrayList<>();
        int remaining = Math.max(0, Math.min(width, filled));
        int dstX = 0;
        while (remaining > 0) {
            int colW = Math.min(TILE, remaining);
            int remH = height;
            int dstY = 0;
            while (remH > 0) {
                int h = Math.min(TILE, remH);
                tiles.add(new Tile(dstX, dstY, TILE - colW, dstY % TILE, colW, h));
                dstY += h;
                remH -= h;
            }
            dstX += colW;
            remaining -= colW;
        }
        return tiles;
    }
}
