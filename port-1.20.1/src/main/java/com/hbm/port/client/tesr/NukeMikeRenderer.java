package com.hbm.port.client.tesr;

import com.hbm.port.block.bomb.nuke.NukeBombEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderNukeMike}: the Ivy Mike model. */
final class NukeMikeRenderer extends NukeRendererBase<NukeBombEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/bombs/ivymike.obj");
    private static final ResourceLocation TEX = tex("textures/models/bombs/ivymike.png");

    @Override
    public void render(NukeBombEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        begin(pose, tile, 0, 180, 0, 270, 90);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
