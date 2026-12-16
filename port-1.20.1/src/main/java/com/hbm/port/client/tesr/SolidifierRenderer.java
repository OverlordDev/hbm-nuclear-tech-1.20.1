package com.hbm.port.client.tesr;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.oil.SolidifierEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderSolidifier}: dummyable facing table, Main, Fluid (1.25 to 0 pivot)
 * tinted with the synced tank fluid colour and the Glass overlay.
 */
final class SolidifierRenderer extends Render3BaseRenderer<SolidifierEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/solidifier.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/solidifier.png");

    @Override
    public void render(SolidifierEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 90, 270, 180, 0);
        part(MESH, "Main", pose, buffers, TEX, light, overlay);

        int fill = tile.tank.getFill();
        if (fill > 0 && tile.tank.getMaxFill() > 0 && tile.tank.getTankType() != HbmFluids.NONE) {
            int color = opaque(tile.tank.getTankType().getColor());
            float height = (float) fill / (float) tile.tank.getMaxFill();
            pose.pushPose();
            pose.translate(0, 1.25, 0);
            pose.scale(1, height, 1);
            pose.translate(0, -1.25, 0);
            var out = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
            MESH.draw("Fluid", pose.last(), out, FULL, overlay, color);
            pose.popPose();
        }

        var glass = buffers.getBuffer(RenderType.entityTranslucent(TEX));
        MESH.draw("Glass", pose.last(), glass, FULL, overlay, argb(0.75F, 1F, 1F, 0x26));
        pose.popPose();
    }
}
