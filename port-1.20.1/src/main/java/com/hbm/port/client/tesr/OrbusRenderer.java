package com.hbm.port.client.tesr;

import com.hbm.port.machine.orbusprecass.OrbusEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderOrbus}: the orbus model at the facing-dependent corner offset, the
 * levitating fluid-tinted sphere ({@code sphere_uv}, scaled by fill fraction, bobbing on the
 * original sine term), and the three SOLID beams shaking out of the top when the tank holds
 * fluid. Beam arguments, seeds and colors are transcribed verbatim.
 */
final class OrbusRenderer extends TesrRenderer<OrbusEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/orbus.obj");
    private static final TesrObjMesh SPHERE = TesrObjMesh.get("models/sphere_uv.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/orbus.png");

    @Override
    public void render(OrbusEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        switch (facing(tile.getBlockState())) {
            case NORTH -> pose.translate(0.5, 0, 0.5);
            case WEST -> pose.translate(0.5, 0, -0.5);
            case EAST -> pose.translate(-0.5, 0, 0.5);
            default -> pose.translate(-0.5, 0, -0.5);
        }

        double scale = tile.tank.getMaxFill() > 0 ? (double) tile.tank.getFill() / tile.tank.getMaxFill() : 0;
        double time = time(tile, partial);

        if (tile.tank.getFill() > 0) {
            pose.pushPose();
            pose.translate(0, 2.5 + Math.sin((time * 0.1) % (Math.PI * 2)) * 0.125 * scale, 0);
            pose.scale((float) scale, (float) scale, (float) scale);
            SPHERE.drawAll(pose.last(), buffers.getBuffer(TesrBeam.SOLID_TYPE), FULL, overlay,
                    tile.tank.getTankType().getColor() | 0xFF000000);
            pose.popPose();
        }

        all(MESH, pose, buffers, TEX, light, overlay);

        if (tile.tank.getFill() > 0) {
            pose.pushPose();
            pose.translate(0, 1, 0);
            float s = (float) scale;
            TesrBeam.pront(pose, buffers, 0, 3, 0, TesrBeam.Wave.SPIRAL, TesrBeam.Beam.SOLID, 0x101020, 0x101020, 0, 1, 0F, 6, s * 0.5F);
            TesrBeam.pront(pose, buffers, 0, 3, 0, TesrBeam.Wave.RANDOM, TesrBeam.Beam.SOLID, 0x202060, 0x202060, (int) (time / 2) % 1000, 6, s, 2, 0.0625F * s);
            TesrBeam.pront(pose, buffers, 0, 3, 0, TesrBeam.Wave.RANDOM, TesrBeam.Beam.SOLID, 0x202060, 0x202060, (int) (time / 4) % 1000, 6, s, 2, 0.0625F * s);
            pose.popPose();
        }

        pose.popPose();
    }
}
