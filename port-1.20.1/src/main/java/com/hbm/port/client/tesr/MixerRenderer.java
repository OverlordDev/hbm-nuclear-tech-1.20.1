package com.hbm.port.client.tesr;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.mixer.MixerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderMixer}: Main body, the rotating Mixer group
 * ({@code prevRotation + (rotation - prevRotation) * partial}, both client-ticked like the
 * original) and the fluid body scaled from the summed fill of all non-NONE tanks and tinted
 * with the output tank's fluid colour at alpha 0.75. The original drew the fluid untextured
 * with depth writes off; the port tints a white texture through {@code entityTranslucent}.
 */
final class MixerRenderer extends Render3BaseRenderer<MixerEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/mixer.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/mixer.png");

    @Override
    public void render(MixerEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        part(MESH, "Main", pose, buffers, TEX, light, overlay);

        pose.pushPose();
        rotY(pose, lerp(tile.prevRotation, tile.rotation, partial));
        part(MESH, "Mixer", pose, buffers, TEX, light, overlay);
        pose.popPose();

        int totalFill = 0;
        int totalMax = 0;
        for (var tank : tile.tanks) {
            if (tank.getTankType() != HbmFluids.NONE) {
                totalFill += tank.getFill();
                totalMax += tank.getMaxFill();
            }
        }
        if (totalFill > 0 && totalMax > 0) {
            int color = withAlpha(tile.tanks[2].getTankType().getColor(), 0xBF);
            pose.pushPose();
            pose.translate(0, 1, 0);
            float scale = (float) totalFill / (float) totalMax * 0.99F;
            pose.scale(1, scale, 1);
            pose.translate(0, -1, 0);
            var out = buffers.getBuffer(RenderType.entityTranslucent(WHITE));
            MESH.draw("Fluid", pose.last(), out, FULL, overlay, color);
            pose.popPose();
        }
        pose.popPose();
    }
}
