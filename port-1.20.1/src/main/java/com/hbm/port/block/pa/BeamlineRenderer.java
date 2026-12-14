package com.hbm.port.block.pa;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid = "hbm", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BeamlineRenderer implements BlockEntityRenderer<PAEntity> {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(PARegistration.Kind.BEAMLINE.entity.get(), context -> new BeamlineRenderer());
    }

    @Override public int getViewDistance() { return 256; }

    @Override public void render(PAEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!tile.getBlockState().getValue(PABlock.WINDOW)) return;
        float flash = Mth.lerp(partial, tile.prevLight, tile.light);
        float red = Math.min(1, 0.9F * flash), blue = Math.min(1, flash);
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(tile.getBlockState().getValue(PABlock.FACING).toYRot() - 90));
        VertexConsumer out = buffers.getBuffer(RenderType.debugQuads());
        Matrix4f matrix = pose.last().pose();
        // BeamlineGlass from beamline.obj. The two sides are untextured and fullbright.
        for (float x : new float[]{-0.375F, 0.375F}) {
            out.vertex(matrix, x, 0.25F, -1).color(red, red, blue, 1).endVertex();
            out.vertex(matrix, x, 0.25F, 1).color(red, red, blue, 1).endVertex();
            out.vertex(matrix, x, 0.75F, 1).color(red, red, blue, 1).endVertex();
            out.vertex(matrix, x, 0.75F, -1).color(red, red, blue, 1).endVertex();
        }
        pose.popPose();
    }
}
