package com.hbm.port.client.tesr;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.turbine.IndustrialTurbineEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderIndustrialTurbine}: facing table (N 180, S 0, W 270, E 90),
 * Turbine, the Gauge turned by {@code 135 - (tankId - STEAM id) * 90} about Z at pivot
 * (0, 1.5, 0), and the Flywheel counter-turned by the client-ticked rotor.
 */
final class IndustrialTurbineRenderer extends Render3BaseRenderer<IndustrialTurbineEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/industrial_turbine.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/industrial_turbine.png");

    @Override
    public void render(IndustrialTurbineEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 180, 0, 270, 90);
        part(MESH, "Turbine", pose, buffers, TEX, light, overlay);

        double gauge = 135D - (tile.tanks[0].getTankType().getId() - HbmFluids.STEAM.getId()) * 90D;
        pose.pushPose();
        pose.translate(0D, 1.5D, 0D);
        rotZ(pose, gauge);
        pose.translate(0D, -1.5D, 0D);
        part(MESH, "Gauge", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.pushPose();
        pose.translate(0D, 1.5D, 0D);
        rotZ(pose, -lerp(tile.lastRotor, tile.rotor, partial));
        pose.translate(0D, -1.5D, 0D);
        part(MESH, "Flywheel", pose, buffers, TEX, light, overlay);
        pose.popPose();
        pose.popPose();
    }
}
