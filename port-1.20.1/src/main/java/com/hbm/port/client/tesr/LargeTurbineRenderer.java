package com.hbm.port.client.tesr;

import com.hbm.port.machine.turbinereformer.LargeTurbineEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderBigTurbine}: pre-rotation 90, the facing table, the -1 Z shift,
 * Body and the Blades spun about Z at pivot (0, 1, 0) by the client-ticked
 * {@code lastRotor -> rotor}. Blades use the original {@code universal_bright} texture
 * ({@code turbofan_blades.png}).
 */
final class LargeTurbineRenderer extends Render3BaseRenderer<LargeTurbineEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/turbine.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/turbine.png");
    private static final ResourceLocation BLADES = tex("textures/models/turbofan_blades.png");

    @Override
    public void render(LargeTurbineEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 90, 270, 180, 0);
        rotY(pose, 90);
        pose.translate(0D, 0D, -1D);

        part(MESH, "Body", pose, buffers, TEX, light, overlay);

        pose.pushPose();
        pose.translate(0D, 1D, 0D);
        rotZ(pose, lerp(tile.lastRotor, tile.rotor, partial));
        pose.translate(0D, -1D, 0D);
        part(MESH, "Blades", pose, buffers, BLADES, light, overlay);
        pose.popPose();
        pose.popPose();
    }
}
