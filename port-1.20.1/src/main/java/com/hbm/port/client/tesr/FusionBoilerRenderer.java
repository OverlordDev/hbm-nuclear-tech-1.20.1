package com.hbm.port.client.tesr;

import com.hbm.port.machine.fusion.FusionBoilerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderFusionBoiler}: facing table and boiler.obj. */
final class FusionBoilerRenderer extends Render3BaseRenderer<FusionBoilerEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/fusion/boiler.obj");
    private static final ResourceLocation TEX = tex("textures/models/fusion/boiler.png");

    @Override
    public void render(FusionBoilerEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 90, 270, 180, 0);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
