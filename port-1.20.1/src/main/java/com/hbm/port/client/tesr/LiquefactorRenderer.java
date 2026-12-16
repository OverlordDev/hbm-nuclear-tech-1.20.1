package com.hbm.port.client.tesr;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.oil.LiquefactorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderLiquefactor} (no facing rotation, as the original): Main, the Fluid
 * body scaled from the synced tank fill and tinted with the fluid colour, then the Glass
 * overlay at (0.75, 1, 1, 0.15). Original untextured fluid / depthMask(false) depth-off
 * draws become white-textured tinted draws through the entity render types.
 */
final class LiquefactorRenderer extends Render3BaseRenderer<LiquefactorEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/liquefactor.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/liquefactor.png");

    @Override
    public void render(LiquefactorEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        part(MESH, "Main", pose, buffers, TEX, light, overlay);

        int fill = tile.tank.getFill();
        if (fill > 0 && tile.tank.getMaxFill() > 0 && tile.tank.getTankType() != HbmFluids.NONE) {
            int color = opaque(tile.tank.getTankType().getColor());
            float height = (float) fill / (float) tile.tank.getMaxFill();
            pose.pushPose();
            pose.translate(0, 1, 0);
            pose.scale(1, height, 1);
            pose.translate(0, -1, 0);
            var out = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
            MESH.draw("Fluid", pose.last(), out, FULL, overlay, color);
            pose.popPose();
        }

        var glass = buffers.getBuffer(RenderType.entityTranslucent(TEX));
        MESH.draw("Glass", pose.last(), glass, FULL, overlay, argb(0.75F, 1F, 1F, 0x26));
        pose.popPose();
    }
}
