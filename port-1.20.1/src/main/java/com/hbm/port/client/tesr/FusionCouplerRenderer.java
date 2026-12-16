package com.hbm.port.client.tesr;

import com.hbm.port.machine.fusion.FusionCouplerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderFusionCoupler}: extra 90 Y turn, facing table and coupler.obj. */
final class FusionCouplerRenderer extends Render3BaseRenderer<FusionCouplerEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/fusion/coupler.obj");
    private static final ResourceLocation TEX = tex("textures/models/fusion/coupler.png");

    @Override
    public void render(FusionCouplerEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 90, 270, 180, 0);
        rotY(pose, 90);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
