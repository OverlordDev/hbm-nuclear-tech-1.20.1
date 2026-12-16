package com.hbm.port.client.tesr;

import com.hbm.port.machine.silex.SilexEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderSILEX}: static model, original dummyable facing table. */
final class SilexRenderer extends Render3BaseRenderer<SilexEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/silex.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/silex.png");

    @Override
    public void render(SilexEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 90, 270, 180, 0);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
