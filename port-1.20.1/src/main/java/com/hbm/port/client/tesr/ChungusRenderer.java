package com.hbm.port.client.tesr;

import com.hbm.port.block.legacy3.ChungusEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderChungus}: Body, the Lever angled by the input tank fluid, and the
 * Blades spinning about Z at the (0, 2.5) pivot driven by the synced rotor fields. The
 * original lever formula uses the fluid's {@code ordinal() - 2}; the port fluid ids stand in
 * for the original ordinals, so the lever rests on the same angle only if the catalog ids
 * line up with the 1.7.10 enum order.
 */
final class ChungusRenderer extends TesrRenderer<ChungusEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/chungus.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/chungus.png");

    @Override
    public void render(ChungusEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        rotY(pose, 90);
        faceY(pose, facing(tile.getBlockState()), 90, 270, 180, 0);
        pose.translate(0, 0, -3);

        part(MESH, "Body", pose, buffers, TEX, light, overlay);

        pose.pushPose();
        pose.translate(0, 0, 4.5);
        rotX(pose, 15 - (tile.tanks[0].getTankType().getId() - 2) * 10);
        pose.translate(0, 0, -4.5);
        part(MESH, "Lever", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.translate(0, 2.5, 0);
        rotZ(pose, -lerp(tile.lastRotor, tile.rotor, partial));
        pose.translate(0, -2.5, 0);
        part(MESH, "Blades", pose, buffers, TEX, light, overlay);

        pose.popPose();
    }
}
