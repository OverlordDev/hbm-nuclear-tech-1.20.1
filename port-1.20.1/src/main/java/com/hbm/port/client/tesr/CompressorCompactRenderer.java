package com.hbm.port.client.tesr;

import com.hbm.port.machine.fluidutil.CompressorCompactEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderCompressorCompact}: static compressor_compact.obj with the facing table. */
final class CompressorCompactRenderer extends Render3BaseRenderer<CompressorCompactEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/compressor_compact.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/compressor_compact.png");

    @Override
    public void render(CompressorCompactEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 90, 270, 180, 0);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
