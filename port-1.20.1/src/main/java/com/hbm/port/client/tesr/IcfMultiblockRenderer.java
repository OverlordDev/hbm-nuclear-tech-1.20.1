package com.hbm.port.client.tesr;

import com.hbm.port.machine.icf.IcfStructEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderICFMultiblock} (bound to {@code TileEntityICFStruct} in the original,
 * the port's {@code struct_icf_core}): the translucent small-cube construction guide of the
 * 17-wide vessel shell around the struct core. {@code SmallBlockPronter} drew 11px cubes
 * (0.3125 side after its 1/16 pixel) at each cell with the per-variant icon; here each cube
 * is textured with the port variant's single block texture, blended at the original 0.75
 * alpha (the port render type keeps depth writing, unlike the original depth-mask-off pass).
 */
final class IcfMultiblockRenderer extends TesrRenderer<IcfStructEntity> {
    private static final String[] TEX = {
            "textures/block/icf_component.png",
            null,
            "textures/block/icf_component.vessel_welded.png",
            null,
            "textures/block/icf_component.structure_bolted.png"};
    private static final float HALF = 0.15625F;
    private static final int COLOR = 0xBFFFFFFF;

    @Override
    public void render(IcfStructEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        faceY(pose, facing(tile.getBlockState()), 270, 90, 0, 180);
        pose.translate(-0.5, 0, -0.5);
        for (int i = -8; i <= 8; i++) {
            small(pose, buffers, light, overlay, 0, 1, 0, i);
            if (i != 0) small(pose, buffers, light, overlay, 0, 0, 0, i);
            small(pose, buffers, light, overlay, 0, -1, 0, i);
            small(pose, buffers, light, overlay, 2, 0, 3, i);
            int meta = Math.abs(i) <= 2 ? 2 : 4;
            for (int j = -1; j <= 1; j++) small(pose, buffers, light, overlay, meta, j, 1, i);
            for (int j = -2; j <= 2; j++) small(pose, buffers, light, overlay, meta, j, 2, i);
            for (int j = -2; j <= 2; j++) if (j != 0) small(pose, buffers, light, overlay, meta, j, 3, i);
            for (int j = -2; j <= 2; j++) small(pose, buffers, light, overlay, meta, j, 4, i);
            for (int j = -1; j <= 1; j++) small(pose, buffers, light, overlay, meta, j, 5, i);
        }
        pose.popPose();
    }

    private static void small(PoseStack pose, MultiBufferSource buffers, int light, int overlay,
            int meta, float x, float y, float z) {
        ResourceLocation texture = tex(TEX[meta]);
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(texture));
        float cx = x + 0.5F, cy = y + 0.5F, cz = z + 0.5F;
        float x0 = cx - HALF, x1 = cx + HALF, y0 = cy - HALF, y1 = cy + HALF, z0 = cz - HALF, z1 = cz + HALF;
        // south (+z), north (-z), west (-x), east (+x), top (+y), bottom (-y); full-texture UVs.
        quad(out, pose, light, overlay, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        quad(out, pose, light, overlay, 0, 0, -1, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        quad(out, pose, light, overlay, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        quad(out, pose, light, overlay, 1, 0, 0, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
        quad(out, pose, light, overlay, 0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        quad(out, pose, light, overlay, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
    }

    private static void quad(VertexConsumer out, PoseStack pose, int light, int overlay,
            float nx, float ny, float nz,
            float x1, float y1, float z1, float x2, float y2, float z2,
            float x3, float y3, float z3, float x4, float y4, float z4) {
        vertex(out, pose, light, overlay, nx, ny, nz, x1, y1, z1, 0, 1);
        vertex(out, pose, light, overlay, nx, ny, nz, x2, y2, z2, 1, 1);
        vertex(out, pose, light, overlay, nx, ny, nz, x3, y3, z3, 1, 0);
        vertex(out, pose, light, overlay, nx, ny, nz, x4, y4, z4, 0, 0);
    }

    private static void vertex(VertexConsumer out, PoseStack pose, int light, int overlay,
            float nx, float ny, float nz, float x, float y, float z, float u, float v) {
        out.vertex(pose.last().pose(), x, y, z).color(COLOR).uv(u, v)
                .overlayCoords(overlay).uv2(light).normal(pose.last().normal(), nx, ny, nz).endVertex();
    }
}
