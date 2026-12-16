package com.hbm.port.client.tesr;

import com.hbm.port.machine.industrial.HydrotreaterEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderHydrotreater}: the static model, no facing rotation (as original). */
final class HydrotreaterRenderer extends TesrRenderer<HydrotreaterEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/hydrotreater.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/hydrotreater.png");

    @Override
    public void render(HydrotreaterEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
