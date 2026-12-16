package com.hbm.port.client.tesr;

import com.hbm.port.machine.fusion.FusionBreederEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderFusionBreeder}: facing table and the {@code Breeder} group of breeder.obj. */
final class FusionBreederRenderer extends Render3BaseRenderer<FusionBreederEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/fusion/breeder.obj");
    private static final ResourceLocation TEX = tex("textures/models/fusion/breeder.png");

    @Override
    public void render(FusionBreederEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 90, 270, 180, 0);
        part(MESH, "Breeder", pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
