package com.hbm.port.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;

/**
 * Client half of the three {@code drawStack} ports: additive-blended tinted texture strips plus
 * the original 30%-alpha white second pass ({@code GL_SRC_ALPHA, GL_ONE}). The segment rectangles
 * come from the pure {@link MoltenColumnSpec}.
 */
public final class MoltenColumnRenderer {
    private MoltenColumnRenderer() { }

    public static void draw(GuiGraphics graphics, ResourceLocation texture, int leftPos, int topPos,
            List<MoltenColumnSpec.Segment> segments) {
        if (segments == null || segments.isEmpty()) return;
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        for (MoltenColumnSpec.Segment segment : segments) {
            if (segment.w() <= 0 || segment.h() <= 0) continue;
            int color = segment.color();
            graphics.setColor(((color >> 16) & 255) / 255F, ((color >> 8) & 255) / 255F, (color & 255) / 255F, 1F);
            graphics.blit(texture, leftPos + segment.destX(), topPos + segment.destY(), segment.u(), segment.v(),
                    segment.w(), segment.h());
            graphics.setColor(1F, 1F, 1F, MoltenColumnSpec.OVERLAY_ALPHA);
            graphics.blit(texture, leftPos + segment.destX(), topPos + segment.destY(), segment.u(), segment.v(),
                    segment.w(), segment.h());
        }
        graphics.setColor(1F, 1F, 1F, 1F);
        RenderSystem.defaultBlendFunc();
    }
}
