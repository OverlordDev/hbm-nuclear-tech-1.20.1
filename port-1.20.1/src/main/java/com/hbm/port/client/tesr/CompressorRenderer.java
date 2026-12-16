package com.hbm.port.client.tesr;

import com.hbm.port.machine.fluidutil.CompressorNormalEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderCompressor}: Compressor, the Pump lifted by
 * {@code lerp(prevPiston, piston) * 3 - 3} and the Fan turning about X at pivot (0, 1.5, 0).
 * The animation fields are already client-ticked by {@link CompressorNormalEntity}.
 */
final class CompressorRenderer extends Render3BaseRenderer<CompressorNormalEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/compressor.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/compressor.png");

    @Override
    public void render(CompressorNormalEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 90, 270, 180, 0);
        part(MESH, "Compressor", pose, buffers, TEX, light, overlay);

        float lift = (float) lerp(tile.prevPiston, tile.piston, partial);
        pose.pushPose();
        pose.translate(0D, lift * 3D - 3D, 0D);
        part(MESH, "Pump", pose, buffers, TEX, light, overlay);
        pose.popPose();

        float fan = (float) lerp(tile.prevFanSpin, tile.fanSpin, partial);
        pose.pushPose();
        pose.translate(0D, 1.5D, 0D);
        rotX(pose, fan);
        pose.translate(0D, -1.5D, 0D);
        part(MESH, "Fan", pose, buffers, TEX, light, overlay);
        pose.popPose();
        pose.popPose();
    }
}
