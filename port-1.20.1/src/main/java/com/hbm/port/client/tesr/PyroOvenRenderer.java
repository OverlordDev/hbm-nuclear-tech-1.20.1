package com.hbm.port.client.tesr;

import com.hbm.port.machine.pyrocoker.PyroOvenEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderPyroOven}: Oven, the Slider offset by {@code sps(anim * 0.125) / 2 - 0.5}
 * and the Fan turning {@code anim * 45} about the (1.5, 0, 1.5) pivot. The port entity has no
 * anim counter; {@code anim} is the world time while {@code isProgressing}.
 */
final class PyroOvenRenderer extends TesrRenderer<PyroOvenEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/pyrooven.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/pyrooven.png");

    @Override
    public void render(PyroOvenEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        faceY(pose, facing(tile.getBlockState()), 180, 0, 270, 90);

        double anim = tile.isProgressing ? time(tile, partial) : 0;

        part(MESH, "Oven", pose, buffers, TEX, light, overlay);

        pose.pushPose();
        pose.translate(sps(anim * 0.125) / 2 - 0.5, 0, 0);
        part(MESH, "Slider", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.pushPose();
        pose.translate(1.5, 0, 1.5);
        rotY(pose, anim * 45 % 360);
        pose.translate(-1.5, 0, -1.5);
        part(MESH, "Fan", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.popPose();
    }
}
