package com.hbm.port.client.tesr;

import com.hbm.port.block.bomb.nuke.NukeBombEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderNukeMan}: the Fat Man model on its own facing table. */
final class NukeManRenderer extends NukeRendererBase<NukeBombEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/bombs/fat_man.obj");
    private static final ResourceLocation TEX = tex("textures/models/FatMan.png");

    @Override
    public void render(NukeBombEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        begin(pose, tile, 0, 270, 90, 0, 180);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
