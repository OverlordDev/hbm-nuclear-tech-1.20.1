package com.hbm.port.client.tesr;

import com.hbm.port.machine.keyforgemisc.MicrowaveEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderMicrowave}: body and window, and the plate spinning at
 * {@code (millis * speed / 10) % 360} about the (0.575, 0, -0.45) pivot while {@code time > 0}.
 * The port block dropped its facing state together with the TESR (its class notes say so), so
 * the original metadata switch becomes the NORTH row (0 degrees).
 */
final class MicrowaveRenderer extends TesrRenderer<MicrowaveEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/microwave.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/microwave.png");

    @Override
    public void render(MicrowaveEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, -0.785, 0.5);
        pose.translate(-0.5, 0, 0.65);

        part(MESH, "mainbody_Cube.001", pose, buffers, TEX, light, overlay);
        part(MESH, "window_Cube.002", pose, buffers, TEX, light, overlay);

        if (tile.time > 0) {
            pose.pushPose();
            pose.translate(0.575, 0, -0.45);
            rotY(pose, (System.currentTimeMillis() * tile.speed / 10D) % 360);
            pose.translate(-0.575, 0, 0.45);
            part(MESH, "plate_Cylinder", pose, buffers, TEX, light, overlay);
            pose.popPose();
        } else {
            part(MESH, "plate_Cylinder", pose, buffers, TEX, light, overlay);
        }

        pose.popPose();
    }
}
