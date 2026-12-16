package com.hbm.port.client.tesr;

import com.hbm.port.machine.fusion.FusionCollectorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderFusionCollector}: facing table and collector.obj. */
final class FusionCollectorRenderer extends Render3BaseRenderer<FusionCollectorEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/fusion/collector.obj");
    private static final ResourceLocation TEX = tex("textures/models/fusion/collector.png");

    @Override
    public void render(FusionCollectorEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 90, 270, 180, 0);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
