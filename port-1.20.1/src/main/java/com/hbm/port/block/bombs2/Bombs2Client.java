package com.hbm.port.block.bombs2;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;

@Mod.EventBusSubscriber(modid = "hbm", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class Bombs2Client implements BlockEntityRenderer<DudEntity> {
    private static final ResourceLocation RING = new ResourceLocation("hbm", "block/bombs2/ring");

    @SubscribeEvent public static void models(ModelEvent.RegisterAdditional event) { event.register(RING); }

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(Bombs2Registration.CRASHED_BOMB.get().asItem(),
                ResourceLocation.fromNamespaceAndPath("hbm", "dud"), (stack, level, living, seed) -> {
                    var tag = stack.getTagElement("BlockStateTag");
                    return tag == null ? 0 : BlockCrashedBomb.TYPE.getValue(tag.getString("dud")).orElse(0);
                }));
    }

    @SubscribeEvent public static void particles(RegisterParticleProvidersEvent event) {
        event.registerSpecial(Bombs2Registration.MUKE.get(), MukeParticle::create);
        event.registerSpecial(Bombs2Registration.MUKE_BF.get(), MukeParticle::create);
    }

    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Bombs2Registration.DUD.get(), ctx -> new Bombs2Client());
        event.registerEntityRenderer(Bombs2Registration.WAVE.get(), EffectRenderer::new);
        event.registerEntityRenderer(Bombs2Registration.ROCKET.get(), EffectRenderer::new);
        event.registerEntityRenderer(Bombs2Registration.SHRAPNEL.get(), ShardRenderer::new);
    }

    @Override public int getViewDistance() { return 256; }

    @Override public void render(DudEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockPos pos = tile.getBlockPos();
        Random random = new Random((pos.getY() + pos.getZ() * 27644437) * 27644437 + pos.getX());
        int type = tile.getBlockState().getValue(BlockCrashedBomb.TYPE);
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees((float) (random.nextDouble() * 360)));
        pose.mulPose(Axis.XP.rotationDegrees((float) (random.nextDouble() * 45 + 45)));
        pose.mulPose(Axis.ZP.rotationDegrees((float) (random.nextDouble() * 360)));
        pose.translate(0, 0, 1 - random.nextDouble() * 2 + (type == 2 ? 1.25 : type == 3 ? 0.5 : 0));
        var renderer = Minecraft.getInstance().getBlockRenderer();
        renderer.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.cutout()), tile.getBlockState(),
                renderer.getBlockModel(tile.getBlockState()), 1, 1, 1, light, overlay);
        pose.popPose();
    }

    static void sparks(BombEffect rocket) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.player.distanceTo(rocket) > 300) return;
        var random = rocket.level().random;
        int rgb = rocket.getEntityData().get(BombEffect.COLOR);
        for (int i = 0; i < 50; i++) {
            var spark = client.particleEngine.createParticle(ParticleTypes.FIREWORK, rocket.getX(), rocket.getY(), rocket.getZ(),
                    0.4 * random.nextGaussian(), 0.4 * random.nextGaussian(), 0.4 * random.nextGaussian());
            if (spark != null) spark.setColor((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F);
        }
    }

    private static final class ShardRenderer extends EntityRenderer<Shrapnel> {
        private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("hbm", "textures/entity/shrapnel.png");
        private final ModelPart model;

        ShardRenderer(EntityRendererProvider.Context context) {
            super(context);
            MeshDefinition mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("shard", CubeListBuilder.create().texOffs(0, 0).addBox(0, 0, 0, 4, 4, 4),
                    PartPose.offset(1, -0.5F, -0.5F));
            model = LayerDefinition.create(mesh, 16, 8).bakeRoot();
        }

        @Override public ResourceLocation getTextureLocation(Shrapnel shard) { return TEXTURE; }

        @Override public void render(Shrapnel shard, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.mulPose(Axis.XP.rotationDegrees(180));
            pose.mulPose(new Quaternionf().fromAxisAngleDeg(1, 1, 1, (shard.tickCount % 360) * 10 + partial));
            model.render(pose, buffers.getBuffer(RenderType.entityCutout(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    private static final class EffectRenderer extends EntityRenderer<BombEffect> {
        EffectRenderer(EntityRendererProvider.Context context) { super(context); }
        @Override public ResourceLocation getTextureLocation(BombEffect effect) { return RING; }

        @Override public void render(BombEffect effect, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            int age = effect.getEntityData().get(BombEffect.AGE);
            Minecraft client = Minecraft.getInstance();
            pose.pushPose();
            if (effect.getType() == Bombs2Registration.WAVE.get()) {
                pose.scale(age, 1, age);
                client.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.translucent()),
                        null, client.getModelManager().getModel(RING), 1, 1, 1, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            } else if (age >= 31) {
                String letter = Character.toString(effect.getEntityData().get(BombEffect.LETTER));
                float time = (age - 31 + partial) / 30;
                float scale = (float) (1 - Math.exp(-4 * time));
                int color = effect.getEntityData().get(BombEffect.COLOR) | Math.max(10, (int) ((1 - time) * 255)) << 24;
                pose.mulPose(entityRenderDispatcher.cameraOrientation());
                pose.scale(-scale, -scale, scale);
                client.font.drawInBatch(letter, -client.font.width(letter) / 2, -client.font.lineHeight / 2, color, false,
                        pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
            }
            pose.popPose();
        }
    }
}
