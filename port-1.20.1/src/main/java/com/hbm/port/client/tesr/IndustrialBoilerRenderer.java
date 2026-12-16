package com.hbm.port.client.tesr;

import com.hbm.port.machine.industrial.IndustrialBoilerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderIndustrialBoiler}: the static model, no facing rotation (as original). */
final class IndustrialBoilerRenderer extends TesrRenderer<IndustrialBoilerEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/industrial_boiler.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/industrial_boiler.png");

    @Override
    public void render(IndustrialBoilerEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
