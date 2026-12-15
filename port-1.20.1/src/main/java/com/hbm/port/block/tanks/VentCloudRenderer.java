package com.hbm.port.block.tanks;

import com.hbm.port.HbmPort;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Random;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class VentCloudRenderer extends EntityRenderer<VentCloud> {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(TanksRegistration.FX.get(), VentCloudRenderer::new);
        event.registerBlockEntityRenderer(TanksRegistration.STATION.get(), context -> new RefuelerRenderer());
    }

    private VentCloudRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override public ResourceLocation getTextureLocation(VentCloud entity) {
        String prefix = switch (entity.kind()) {
            case CHLORINE -> "chlorine";
            case PINK -> "pc";
            default -> "cloud";
        };
        int frame = Math.min(8, 1 + entity.tickCount / (entity.lifetime() / 8));
        return new ResourceLocation("hbm", "textures/entity/tanks/" + prefix + frame + ".png");
    }

    @Override public void render(VentCloud cloud, float yaw, float partial, PoseStack poses, MultiBufferSource buffers, int light) {
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(getTextureLocation(cloud)));
        Random shades = new Random(cloud.getId());
        Random random = new Random(100);
        poses.pushPose();
        poses.scale(3.75F, 3.75F, 3.75F);
        for (int i = 0; i < 5; i++) {
            float color = 1 - shades.nextInt(10) * .05F;
            poses.pushPose();
            poses.translate((random.nextGaussian() - 1) * .15, (random.nextGaussian() - 1) * .15, (random.nextGaussian() - 1) * .15);
            float size = (float) (random.nextDouble() * .5 + .25);
            poses.scale(size, size, size);
            poses.mulPose(entityRenderDispatcher.cameraOrientation());
            vertex(out, poses.last(), color, light, 0, 1);
            vertex(out, poses.last(), color, light, 1, 1);
            vertex(out, poses.last(), color, light, 1, 0);
            vertex(out, poses.last(), color, light, 0, 0);
            poses.popPose();
        }
        poses.popPose();
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float color, int light, float u, float v) {
        out.vertex(pose.pose(), u - .5F, .75F - v, 0).color(color, color, color, 1F).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.normal(), 0, 1, 0).endVertex();
    }
}
