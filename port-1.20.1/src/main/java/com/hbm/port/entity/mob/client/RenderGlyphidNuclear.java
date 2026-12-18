package com.hbm.port.entity.mob.client;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.glyphid.EntityGlyphid;
import com.hbm.port.entity.glyphid.EntityGlyphidNuclear;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Port of {@code com.hbm.render.entity.mob.RenderGlyphidNuclear}: the glyphid pose plus the
 * death-swell scale/flash of {@code preRenderCallback}/{@code getColorMultiplier} and the
 * carried mini-nuke ({@code projectiles.obj} group {@code MiniNuke} with
 * {@code mini_nuke.png}, translated (0, 1, 0) and rotated 90 degrees about X like the
 * original).
 *
 * <p>Substitutions: the swell math is verbatim ({@code deathTime} over 95 for scale, over 20
 * for the colour flash). The flash only scales the vertex alpha, which the cutout render type
 * mostly ignores, so the alpha is kept opaque while alive and the smooth-shading toggle has no
 * 1.20.1 equivalent.</p>
 */
public class RenderGlyphidNuclear extends RenderGlyphid {
    private static final ResourceLocation MINI_NUKE_TEX =
            new ResourceLocation(HbmPort.MOD_ID, "textures/models/projectiles/mini_nuke.png");
    private static MobObjMesh projectiles;

    public RenderGlyphidNuclear(EntityRendererProvider.Context context) {
        super(context);
    }

    private static MobObjMesh projectiles() {
        if (projectiles == null) projectiles = MobObjMesh.load("models/projectiles/projectiles.obj");
        return projectiles;
    }

    @Override
    protected int vertexColor(EntityGlyphid glyphid, float partial) {
        if (!(glyphid instanceof EntityGlyphidNuclear nuclear) || nuclear.deathTime <= 0) return -1;
        float swell = (float) (nuclear.deathTime + partial) / 20F;
        int alpha = (int) (swell * 0.2F * 255.0F);
        if ((int) (swell * 10.0F) % 4 < 2) alpha = (int) (alpha * 0.75F);
        alpha = Mth.clamp(alpha, 0, 255);
        return alpha << 24 | 0x00FFFFFF;
    }

    @Override
    protected void applyExtraScale(EntityGlyphid glyphid, PoseStack poses, float partial) {
        if (!(glyphid instanceof EntityGlyphidNuclear nuclear)) return;
        float swell = (float) (nuclear.deathTime + partial) / 95F;
        float flash = 1.0F + Mth.sin(swell * 100.0F) * swell * 0.01F;
        swell = Mth.clamp(swell, 0.0F, 1.0F);
        swell *= swell;
        swell *= swell;
        float scaleHorizontal = (1.0F + swell * 0.4F) * flash;
        float scaleVertical = (1.0F + swell * 0.1F) / flash;
        poses.scale(scaleHorizontal, scaleVertical, scaleHorizontal);
    }

    @Override
    protected void drawExtra(EntityGlyphid glyphid, PoseStack poses, MultiBufferSource buffers,
                             int light, int overlay, float partial) {
        // Original: shade smooth, translate(0, 1, 0), rotateX(90), bind mini_nuke, renderPart.
        poses.pushPose();
        poses.translate(0, 1, 0);
        poses.mulPose(Axis.XP.rotationDegrees(90F));
        var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(MINI_NUKE_TEX));
        projectiles().draw("MiniNuke", poses.last(), buffer, light, overlay, -1);
        poses.popPose();
    }
}
