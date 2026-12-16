package com.hbm.port.client.tesr;

import com.hbm.port.block.bomb.nuke.NukeBomb2Entity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderNukeFstbmb}: Body + Balefire, and while loaded the classic glint (two
 * scrolling passes over the Balefire part; the original texture-matrix rotate/scale is reduced
 * to a UV scroll here) plus the red mm:ss countdown font at the original transform.
 */
final class NukeFstbmbRenderer extends NukeRendererBase<NukeBomb2Entity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/bombs/fstbmb.obj");
    private static final ResourceLocation TEX = tex("textures/models/bombs/fstbmb.png");
    private static final ResourceLocation GLINT = tex("textures/misc/glintbf.png");
    private static final int GLINT_COLOR = 0xFF009E1D;

    @Override
    public void render(NukeBomb2Entity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        begin(pose, tile, 0, 90, 270, 180, 0);
        part(MESH, "Body", pose, buffers, TEX, light, overlay);
        part(MESH, "Balefire", pose, buffers, TEX, light, overlay);
        if (tile.loaded) {
            double offset = time(tile, partial);
            var glintBuffer = buffers.getBuffer(RenderType.entityTranslucent(GLINT));
            for (int k = 0; k < 2; k++) {
                float movement = (float) (offset * (0.001F + k * 0.003F) * 5F);
                MESH.draw("Balefire", pose.last(), glintBuffer, FULL, overlay, GLINT_COLOR, 0F, -movement * 2F);
            }
            pose.pushPose();
            pose.translate(0.815, 0.9275, 0.5);
            pose.scale(0.04F, -0.04F, 0.04F);
            rotY(pose, 90);
            pose.translate(0, 1, 0);
            Font font = Minecraft.getInstance().font;
            font.drawInBatch(tile.getMinutes() + ":" + tile.getSeconds(), 0, 0, 0xFFFF0000, false,
                    pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, FULL);
            pose.popPose();
        }
        pose.popPose();
    }
}
