package com.hbm.port.client.tesr;

import com.hbm.port.block.legacy3.TrackingRadarEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderTrackingRadar}: Base, Mount yawed by {@code rot}, Dish pitched by
 * {@code lift + 90} about X at the (0, 9.375) pivot. Driven by the synced rot/lift fields.
 */
final class TrackingRadarRenderer extends TesrRenderer<TrackingRadarEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/tracking_radar.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/tracking_radar.png");

    @Override
    public void render(TrackingRadarEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        rotY(pose, 90);

        part(MESH, "Base", pose, buffers, TEX, light, overlay);
        rotY(pose, lerp(tile.prevRot, tile.rot, partial));
        part(MESH, "Mount", pose, buffers, TEX, light, overlay);
        pose.translate(0, 9.375, 0);
        rotX(pose, lerp(tile.prevLift, tile.lift, partial) + 90);
        pose.translate(0, -9.375, 0);
        part(MESH, "Dish", pose, buffers, TEX, light, overlay);

        pose.popPose();
    }
}
