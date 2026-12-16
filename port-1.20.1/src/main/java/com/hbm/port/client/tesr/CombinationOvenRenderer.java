package com.hbm.port.client.tesr;

import com.hbm.port.machine.utilmachines.CombinationOvenEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderFurnaceCombination}: the static oven model and, while {@code wasOn},
 * the camera-facing flame billboard (1 wide, 3 tall, at y 1.75) scrolling the original
 * {@code rbmk_fire} strip at {@code (time / 2 % 14)} with its original UV math
 * ({@code u = index % 5 * (1/14)}), additively blended at full brightness. The original
 * disables depth writing for the flame; the 1.20.1 entity-translucent type used here keeps
 * depth writes, so overlapping flame can occlude differently at glancing angles.
 */
final class CombinationOvenRenderer extends TesrRenderer<CombinationOvenEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/combination_oven.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/combination_oven.png");
    private static final ResourceLocation FLAME = tex("textures/particle/rbmk_fire.png");

    @Override
    public void render(CombinationOvenEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        all(MESH, pose, buffers, TEX, light, overlay);

        if (tile.wasOn) {
            pose.pushPose();
            pose.translate(0, 1.75, 0);
            float yaw = Minecraft.getInstance().gameRenderer.getMainCamera().getYRot();
            rotY(pose, -yaw);
            int texIndex = (int) (time(tile, partial) / 2 % 14);
            float f0 = 1F / 14F;
            float uMin = texIndex % 5 * f0;
            float uMax = uMin + f0;
            VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(FLAME));
            var matrix = pose.last();
            vertex(out, matrix, -1, 0, 0, uMax, 1);
            vertex(out, matrix, -1, 3, 0, uMax, 0);
            vertex(out, matrix, 1, 3, 0, uMin, 0);
            vertex(out, matrix, 1, 0, 0, uMin, 1);
            pose.popPose();
        }

        pose.popPose();
    }

    private static void vertex(VertexConsumer out, com.mojang.blaze3d.vertex.PoseStack.Pose pose, float x, float y, float z, float u, float v) {
        out.vertex(pose.pose(), x, y, z).color(-1).uv(u, v).overlayCoords(0).uv2(FULL)
                .normal(pose.normal(), 0, 1, 0).endVertex();
    }
}
