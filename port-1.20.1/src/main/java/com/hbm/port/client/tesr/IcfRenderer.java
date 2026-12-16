package com.hbm.port.client.tesr;

import com.hbm.port.machine.icf.IcfReactorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderICF}: the whole ICF model. The port block carries no FACING state, so
 * the NORTH row of the original switch (90 degrees) is used unconditionally.
 */
final class IcfRenderer extends TesrRenderer<IcfReactorEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/reactors/icf.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/icf.png");

    @Override
    public void render(IcfReactorEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        rotY(pose, 90);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
