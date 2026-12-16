package com.hbm.port.client.tesr;

import com.hbm.port.machine.slopperradiolysis.RadiolysisEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderRadiolysis}: the static model with its facing switch. */
final class RadiolysisRenderer extends TesrRenderer<RadiolysisEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/radiolysis.obj");
    private static final ResourceLocation TEX = tex("textures/models/radiolysis.png");

    @Override
    public void render(RadiolysisEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        faceY(pose, facing(tile.getBlockState()), 180, 0, 90, 270);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
