package com.hbm.port.client.tesr;

import com.hbm.port.machine.battery.BatteryTankEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderBAT9000}: the tank model, a hazard diamond plate on each of the four
 * faces (45 degree base rotation, then 90 degree steps, at the original 2.5/2.25 offset and
 * 1/0.75/0.75 scale), and the four unlit fluid-level panels whose height is
 * {@code fill * 1.5 / maxFill} from y 1.5 at the original 2.2 offsets. The original
 * {@code DiamondPronter} also draws poison/flammability/reactivity digits and a symbol from
 * the same atlas; the port {@code HbmFluid} carries no 0-5 hazard ratings or symbol (only
 * traits on a different scale), so only the diamond plate itself is drawn.
 */
final class Bat9000Renderer extends TesrRenderer<BatteryTankEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/bat9000.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/bat9000.png");
    private static final ResourceLocation TEX_DIAMOND = tex("textures/models/misc/danger_diamond.png");

    @Override
    public void render(BatteryTankEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        all(MESH, pose, buffers, TEX, light, overlay);

        if (!tile.tank.getTankType().isNone()) {
            pose.pushPose();
            rotY(pose, 45);
            VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(TEX_DIAMOND));
            for (int j = 0; j < 4; j++) {
                pose.pushPose();
                pose.translate(2.5, 2.25, 0);
                pose.scale(1F, 0.75F, 0.75F);
                var matrix = pose.last();
                float p = 1F / 256F;
                diamondVertex(out, matrix, 0F, 0.5F, -0.5F, p * 144, p * 45);
                diamondVertex(out, matrix, 0F, 0.5F, 0.5F, p * 5, p * 45);
                diamondVertex(out, matrix, 0F, -0.5F, 0.5F, p * 5, p * 184);
                diamondVertex(out, matrix, 0F, -0.5F, -0.5F, p * 144, p * 184);
                pose.popPose();
                rotY(pose, 90);
            }
            pose.popPose();
        }

        double height = tile.tank.getMaxFill() > 0 ? tile.tank.getFill() * 1.5D / tile.tank.getMaxFill() : 0;
        if (height > 0) {
            double off = 2.2;
            int color = tile.tank.getTankType().getColor() | 0xFF000000;
            VertexConsumer out = buffers.getBuffer(TesrBeam.SOLID_TYPE);
            panel(out, pose, color, -off, 1.5, -0.5, -off, 1.5 + height, -0.5, -off, 1.5 + height, 0.5, -off, 1.5, 0.5);
            panel(out, pose, color, off, 1.5, -0.5, off, 1.5 + height, -0.5, off, 1.5 + height, 0.5, off, 1.5, 0.5);
            panel(out, pose, color, -0.5, 1.5, -off, -0.5, 1.5 + height, -off, 0.5, 1.5 + height, -off, 0.5, 1.5, -off);
            panel(out, pose, color, -0.5, 1.5, off, -0.5, 1.5 + height, off, 0.5, 1.5 + height, off, 0.5, 1.5, off);
        }

        pose.popPose();
    }

    private static void diamondVertex(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z, float u, float v) {
        out.vertex(pose.pose(), x, y, z).color(-1).uv(u, v).overlayCoords(0).uv2(FULL)
                .normal(pose.normal(), 1, 0, 0).endVertex();
    }

    private static void panel(VertexConsumer out, PoseStack pose, int color,
                              double x1, double y1, double z1, double x2, double y2, double z2,
                              double x3, double y3, double z3, double x4, double y4, double z4) {
        vertex(out, pose, x1, y1, z1, color);
        vertex(out, pose, x2, y2, z2, color);
        vertex(out, pose, x3, y3, z3, color);
        vertex(out, pose, x4, y4, z4, color);
    }

    private static void vertex(VertexConsumer out, PoseStack pose, double x, double y, double z, int color) {
        out.vertex(pose.last().pose(), (float) x, (float) y, (float) z).color(color)
                .uv(0, 0).overlayCoords(0).uv2(FULL).normal(pose.last().normal(), 0, 1, 0).endVertex();
    }
}
