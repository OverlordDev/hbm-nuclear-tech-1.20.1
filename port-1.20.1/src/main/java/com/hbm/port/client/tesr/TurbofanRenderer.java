package com.hbm.port.client.tesr;

import com.hbm.port.machine.powergen.TurbofanEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderTurbofan}: Body, Blades spinning about Z at the (0, 1.5) pivot, and
 * the Afterburner plate bound to the back or afterburner texture by {@code afterburner == 0}.
 * The port entity has no spin accumulator; blades turn at a fixed 15 degrees per tick while
 * {@code wasOn} instead of spooling with the original momentum model.
 */
final class TurbofanRenderer extends TesrRenderer<TurbofanEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/turbofan.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/turbofan.png");
    private static final ResourceLocation TEX_BACK = tex("textures/models/machines/turbofan_back.png");
    private static final ResourceLocation TEX_BURN = tex("textures/models/machines/turbofan_afterburner.png");

    @Override
    public void render(TurbofanEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        faceY(pose, facing(tile.getBlockState()), 90, 270, 180, 0);

        part(MESH, "Body", pose, buffers, TEX, light, overlay);

        pose.pushPose();
        pose.translate(0, 1.5, 0);
        rotZ(pose, tile.wasOn ? -(time(tile, partial) * 15) : 0);
        pose.translate(0, -1.5, 0);
        part(MESH, "Blades", pose, buffers, TEX, light, overlay);
        pose.popPose();

        part(MESH, "Afterburner", pose, buffers, tile.afterburner == 0 ? TEX_BACK : TEX_BURN, light, overlay);

        pose.popPose();
    }
}
