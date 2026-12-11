package com.hbm.port.machine.solar;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;

/**
 * Moving heliostat panel, ported from the mirror part of {@code RenderMirror}.
 *
 * <p>The original renderer translated to the block centre, then rotated the {@code Mirror} group
 * around X by {@code -asin(dy / dist) + PI / 2} and around Y by {@code -atan2(dz, dx) - PI / 2},
 * with the pivot one block above the block floor. When the target is not above the mirror it drew
 * the group flat instead. This renderer performs the same transform on a baked OBJ that contains
 * only the original {@code Mirror} group; the static {@code Base} group is the block model.</p>
 */
public class SolarMirrorRenderer implements BlockEntityRenderer<SolarMirrorEntity> {
    public SolarMirrorRenderer(BlockEntityRendererProvider.Context context) { }

    @Override public void render(SolarMirrorEntity mirror, float partialTick, PoseStack pose, MultiBufferSource buffer,
                                 int packedLight, int packedOverlay) {
        BakedModel model = SolarClient.panelModel();
        if (model == null) return;

        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);

        int dx = mirror.tX - mirror.getBlockPos().getX();
        int dy = mirror.tY - mirror.getBlockPos().getY();
        int dz = mirror.tZ - mirror.getBlockPos().getZ();
        double dist = Math.sqrt((double) (dx * dx + dy * dy + dz * dz));

        if (mirror.tY > mirror.getBlockPos().getY() && dist > 1.0E-4D) {
            double pitch = -Math.asin(dy / dist) + Math.PI / 2D;
            double yaw = -Math.atan2(dz, dx) - Math.PI / 2D;
            pose.translate(0.0D, 1.0D, 0.0D);
            pose.mulPose(Axis.YP.rotation((float) yaw));
            pose.mulPose(Axis.XP.rotation((float) pitch));
            pose.translate(0.0D, -1.0D, 0.0D);
        }

        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffer.getBuffer(RenderType.cutout()), null, model, 1.0F, 1.0F, 1.0F, packedLight, packedOverlay);
        pose.popPose();
    }
}
