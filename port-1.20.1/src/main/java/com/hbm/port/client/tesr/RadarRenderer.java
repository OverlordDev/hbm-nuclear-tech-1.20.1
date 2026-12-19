package com.hbm.port.client.tesr;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.satellite.RadarEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code com.hbm.render.tileentity.RenderRadar}: the radar base and the dish rotating
 * with the machine's interpolated sweep angle.
 */
public final class RadarRenderer implements BlockEntityRenderer<RadarEntity> {
    private static final ResourceLocation BASE = ResourceLocation.fromNamespaceAndPath(
            HbmPort.MOD_ID, "textures/models/machines/radar_base.png");
    private static final ResourceLocation DISH = ResourceLocation.fromNamespaceAndPath(
            HbmPort.MOD_ID, "textures/models/machines/radar_dish.png");
    private static TesrObjMesh mesh;

    public RadarRenderer(BlockEntityRendererProvider.Context context) { }

    @Override
    public void render(RadarEntity radar, float partial, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        if (mesh == null) mesh = TesrObjMesh.get("models/machines/radar.obj");

        pose.pushPose();
        pose.translate(0.5D, 0D, 0.5D);
        pose.mulPose(Axis.YP.rotationDegrees(180F));

        mesh.draw("Base", pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(BASE)),
                light, overlay, -1);

        pose.mulPose(Axis.YN.rotationDegrees(
                radar.prevRotation + (radar.rotation - radar.prevRotation) * partial));
        pose.translate(-0.125D, 0D, 0D);
        mesh.draw("Dish", pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(DISH)),
                light, overlay, -1);
        pose.popPose();
    }
}
