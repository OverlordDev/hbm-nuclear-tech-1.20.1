package com.hbm.port.client.tesr;

import com.hbm.port.machine.icf.IcfControllerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;

/**
 * Port of {@code RenderICFController}: while {@code laserLength > 0}, the single SPIRAL SOLID
 * beam (outer 0x202020, inner 0x100000, 10 layers of 0.125) along +X from the controller
 * center, at full brightness. The block itself keeps its cube model, as in the original,
 * where this TESR drew only the beam.
 */
final class IcfControllerRenderer extends TesrRenderer<IcfControllerEntity> {

    @Override
    public void render(IcfControllerEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (tile.laserLength <= 0) return;
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        rotY(pose, 90);
        faceY(pose, facing(tile.getBlockState()), 0, 180, 90, 270);
        TesrBeam.pront(pose, buffers, tile.laserLength, 0, 0, TesrBeam.Wave.SPIRAL, TesrBeam.Beam.SOLID,
                0x202020, 0x100000, 0, 1, 0F, 10, 0.125F);
        pose.popPose();
    }
}
