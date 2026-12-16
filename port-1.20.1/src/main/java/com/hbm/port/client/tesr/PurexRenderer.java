package com.hbm.port.client.tesr;

import com.hbm.port.machine.cyclotron.PurexEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderPUREX}: Base, Frame (block five above the core, the original test),
 * the Fan spinning about Z at pivot (1.5, 1.25) by {@code anim * 45}, and the Pump sliding by
 * {@code sps(anim * 0.25) * 0.5}. The port entity has no {@code anim} counter; {@code anim} is
 * the world time while the machine is processing ({@code progress > 0}).
 */
final class PurexRenderer extends TesrRenderer<PurexEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/purex.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/purex.png");

    @Override
    public void render(PurexEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        rotY(pose, 90);
        faceY(pose, facing(tile.getBlockState()), 0, 180, 90, 270);

        double anim = tile.progress > 0 ? time(tile, partial) : 0;

        part(MESH, "Base", pose, buffers, TEX, light, overlay);
        if (blockAbove(tile, 5)) part(MESH, "Frame", pose, buffers, TEX, light, overlay);

        pose.pushPose();
        pose.translate(1.5, 1.25, 0);
        rotZ(pose, anim * 45);
        pose.translate(-1.5, -1.25, 0);
        part(MESH, "Fan", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.pushPose();
        pose.translate(sps(anim * 0.25) * 0.5, 0, 0);
        part(MESH, "Pump", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.popPose();
    }
}
