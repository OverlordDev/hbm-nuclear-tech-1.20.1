package com.hbm.port.client.tesr;

import com.hbm.port.block.bomb.nuke.NukeBombEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderNukeBoy}: the LilBoy model shifted -2 after the facing rotation. */
final class NukeBoyRenderer extends NukeRendererBase<NukeBombEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/LilBoy1.obj");
    private static final ResourceLocation TEX = tex("textures/models/lilboy.png");

    @Override
    public void render(NukeBombEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        begin(pose, tile, 0, 90, 270, 180, 0);
        pose.translate(-2, 0, 0);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
