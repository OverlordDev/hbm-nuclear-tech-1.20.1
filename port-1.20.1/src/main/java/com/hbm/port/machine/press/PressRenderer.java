package com.hbm.port.machine.press;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.Mth;

/** Renders the moving head with the same transform as RenderPress. */
public class PressRenderer implements BlockEntityRenderer<PressEntity> {
    public PressRenderer(BlockEntityRendererProvider.Context context) { }

    @Override public void render(PressEntity press, float partialTick, PoseStack pose, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        BakedModel model = PressClient.headModel();
        if (model == null) return;
        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);
        pose.scale(0.99F, 1.0F, 0.99F);
        double p = (press.lastPress + (press.renderPress - press.lastPress) * partialTick) / (double) PressEntity.MAX_PRESS;
        pose.translate(0.0D, Mth.clamp(1.0D - p, 0.0D, 1.0D) * 0.875D, 0.0D);
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffer.getBuffer(RenderType.cutout()),
                null, model, 1.0F, 1.0F, 1.0F, packedLight, packedOverlay);
        pose.popPose();
    }
}
