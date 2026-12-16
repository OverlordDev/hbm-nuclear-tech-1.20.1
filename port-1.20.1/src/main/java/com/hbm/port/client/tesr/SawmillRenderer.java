package com.hbm.port.client.tesr;

import com.hbm.port.machine.sawmill.SawmillEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderSawmill}: Main, the Blade (only with {@code hasBlade}) and the two
 * counter-rotating gears driven by the client-ticked {@code lastSpin -> spin} value.
 */
final class SawmillRenderer extends Render3BaseRenderer<SawmillEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/sawmill.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/sawmill.png");

    @Override
    public void render(SawmillEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 180, 0, 270, 90);
        float rot = (float) lerp(tile.lastSpin, tile.spin, partial);
        part(MESH, "Main", pose, buffers, TEX, light, overlay);

        if (tile.hasBlade) {
            pose.pushPose();
            pose.translate(0, 1.375, 0);
            rotZ(pose, -rot * 2F);
            pose.translate(0, -1.375, 0);
            part(MESH, "Blade", pose, buffers, TEX, light, overlay);
            pose.popPose();
        }

        pose.pushPose();
        pose.translate(0.5625, 1.375, 0);
        rotZ(pose, rot);
        pose.translate(-0.5625, -1.375, 0);
        part(MESH, "GearLeft", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.pushPose();
        pose.translate(-0.5625, 1.375, 0);
        rotZ(pose, -rot);
        pose.translate(0.5625, -1.375, 0);
        part(MESH, "GearRight", pose, buffers, TEX, light, overlay);
        pose.popPose();
        pose.popPose();
    }
}
