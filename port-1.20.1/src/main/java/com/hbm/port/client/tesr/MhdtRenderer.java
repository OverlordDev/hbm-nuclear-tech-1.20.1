package com.hbm.port.client.tesr;

import com.hbm.port.machine.fusion.FusionMhdtEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderFusionMHDT}: facing table, the Turbine body and the Coils turned
 * about X at pivot (0, 1.5, 0) by {@code lerp(prevRotor, rotor) % 15}, both driven by the
 * synced client-ticked rotor fields.
 */
final class MhdtRenderer extends Render3BaseRenderer<FusionMhdtEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/fusion/mhdt.obj");
    private static final ResourceLocation TEX = tex("textures/models/fusion/mhdt.png");

    @Override
    public void render(FusionMhdtEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 90, 270, 180, 0);
        part(MESH, "Turbine", pose, buffers, TEX, light, overlay);

        float rot = (float) lerp(tile.prevRotor, tile.rotor, partial) % 15F;
        pose.pushPose();
        pose.translate(0D, 1.5D, 0D);
        rotX(pose, rot);
        pose.translate(0D, -1.5D, 0D);
        part(MESH, "Coils", pose, buffers, TEX, light, overlay);
        pose.popPose();
        pose.popPose();
    }
}
