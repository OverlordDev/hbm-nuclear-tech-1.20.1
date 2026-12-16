package com.hbm.port.client.tesr;

import com.hbm.port.machine.fel.FelEntity;
import com.hbm.port.machine.fel.FelWavelength;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderFEL}: facing table (N 0, S 180, W 90, E 270), fel.obj with fel.png,
 * then the two original beams after a (0, 1.5, -1.5) shift: a SPIRAL SOLID beam with start 0,
 * segments 1, size 0, layers 2, thickness 0.0625 and a RANDOM SOLID beam seeded
 * {@code worldTime % 1000 / 2} with {@code (length / 2) + 1} segments, size/thickness 0.0625,
 * both only when {@code power > 1250 * 2^ordinal}, on, non-NULL and {@code distance - 3 > 0}.
 */
final class FelRenderer extends Render3BaseRenderer<FelEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/fel.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/fel.png");

    @Override
    public void render(FelEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 0, 180, 90, 270);
        all(MESH, pose, buffers, TEX, light, overlay);

        long worldTime = tile.getLevel() == null ? 0L : tile.getLevel().getGameTime();
        int color;
        if (tile.mode.renderedBeamColor == 0) {
            color = Color.HSBtoRGB(worldTime / 50.0F, 0.5F, 0.1F) & 0xFFFFFF;
        } else {
            color = tile.mode.renderedBeamColor;
        }
        int length = tile.distance - 3;
        pose.translate(0D, 1.5D, -1.5D);
        if (tile.power > FelWavelength.POWER_REQUIREMENT * Math.pow(2D, tile.mode.ordinal())
                && tile.isOn && tile.mode != FelWavelength.NULL && length > 0) {
            TesrBeam.pront(pose, buffers, 0D, 0D, -length - 1D, TesrBeam.Wave.SPIRAL, TesrBeam.Beam.SOLID,
                    color, color, 0, 1, 0F, 2, 0.0625F);
            TesrBeam.pront(pose, buffers, 0D, 0D, -length - 1D, TesrBeam.Wave.RANDOM, TesrBeam.Beam.SOLID,
                    color, color, (int) (worldTime % 1000L / 2L), (length / 2) + 1, 0.0625F, 2, 0.0625F);
        }
        pose.popPose();
    }
}
