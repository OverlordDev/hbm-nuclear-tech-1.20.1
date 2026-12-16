package com.hbm.port.client.tesr;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.fx.BlackHoleEntity;
import com.hbm.port.entity.fx.BombletZetaEntity;
import com.hbm.port.entity.fx.BurningFoeqEntity;
import com.hbm.port.entity.fx.ChlorineFxEntity;
import com.hbm.port.entity.fx.CloudFxEntity;
import com.hbm.port.entity.fx.CloudTomEntity;
import com.hbm.port.entity.fx.CogEntity;
import com.hbm.port.entity.fx.CoinEntity;
import com.hbm.port.entity.fx.DisperserCanisterEntity;
import com.hbm.port.entity.fx.EmpLogicEntity;
import com.hbm.port.entity.fx.FallingBlockNtEntity;
import com.hbm.port.entity.fx.FallingBuildingEntity;
import com.hbm.port.entity.fx.FogFxEntity;
import com.hbm.port.entity.fx.FxEntityRegistration;
import com.hbm.port.entity.fx.ModFxEntity;
import com.hbm.port.entity.fx.OrangeFxEntity;
import com.hbm.port.entity.fx.OrbitalLaserEntity;
import com.hbm.port.entity.fx.PinkCloudFxEntity;
import com.hbm.port.entity.fx.QuasarEntity;
import com.hbm.port.entity.fx.RagingVortexEntity;
import com.hbm.port.entity.fx.SawbladeEntity;
import com.hbm.port.entity.fx.SpearEntity;
import com.hbm.port.entity.fx.TomEntity;
import com.hbm.port.entity.fx.VortexEntity;
import com.hbm.port.entity.fx.ZirnoxDebrisEntity;
import com.hbm.port.missile.AbmMissileEntity;
import com.hbm.port.missile.MissileEntity;
import com.hbm.port.missile.MissileRegistration;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;

/**
 * Client-only renderers of the fxentities1 entities, using the port's {@link TesrObjMesh} loader
 * and the original OBJ models/textures (copied byte-identically). The original immediate-mode GL
 * drawing is mapped to 1.20.1 entity render types: textured models use cutout/translucent entity
 * render types, additive layers use {@link TesrBeam#SOLID_TYPE}, and the particle clouds use
 * translucent billboards with the original chlorine/pc/cloud/orange 8-frame item sprites.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FxRenderers {
    private FxRenderers() { }

    private static ResourceLocation id(String path) { return new ResourceLocation(HbmPort.MOD_ID, path); }
    private static ResourceLocation model(String path) { return ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, path); }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MissileRegistration.MISSILE_ENTITY.get(), MissileRenderer::new);
        event.registerEntityRenderer(FxEntityRegistration.ABM.get(), AbmRenderer::new);
        for (var type : List.of(FxEntityRegistration.MISSILE_EMP, FxEntityRegistration.MISSILE_EMP_STRONG,
                FxEntityRegistration.MISSILE_TAINT, FxEntityRegistration.MISSILE_MICRONUCLEAR,
                FxEntityRegistration.MISSILE_BLACKHOLE, FxEntityRegistration.MISSILE_SCHRABIDIUM,
                FxEntityRegistration.MISSILE_STEALTH, FxEntityRegistration.MISSILE_SHUTTLE,
                FxEntityRegistration.MISSILE_DOOMSDAY_RUSTED)) {
            event.registerEntityRenderer(type.get(), MissileRenderer::new);
        }
        event.registerEntityRenderer(FxEntityRegistration.TOM.get(), TomRenderer::new);
        event.registerEntityRenderer(FxEntityRegistration.TOM_BLAST.get(), EmptyRenderer::new);
        event.registerEntityRenderer(FxEntityRegistration.CLOUD_TOM.get(), CloudTomRenderer::new);
        event.registerEntityRenderer(FxEntityRegistration.ORBITAL_LASER.get(), OrbitalLaserRenderer::new);
        event.registerEntityRenderer(FxEntityRegistration.BLACKHOLE.get(), BlackHoleRenderer::new);
        event.registerEntityRenderer(FxEntityRegistration.VORTEX.get(), BlackHoleRenderer::new);
        event.registerEntityRenderer(FxEntityRegistration.RAGING_VORTEX.get(), BlackHoleRenderer::new);
        event.registerEntityRenderer(FxEntityRegistration.QUASAR.get(), BlackHoleRenderer::new);
        event.registerEntityRenderer(FxEntityRegistration.SPEAR.get(), SpearRenderer::new);
        event.registerEntityRenderer(FxEntityRegistration.CHLORINE_FX.get(),
                ctx -> new MultiCloudRenderer(ctx, "chlorine"));
        event.registerEntityRenderer(FxEntityRegistration.PINK_CLOUD_FX.get(),
                ctx -> new MultiCloudRenderer(ctx, "pc"));
        event.registerEntityRenderer(FxEntityRegistration.CLOUD_FX.get(),
                ctx -> new MultiCloudRenderer(ctx, "cloud"));
        event.registerEntityRenderer(FxEntityRegistration.ORANGE_FX.get(),
                ctx -> new MultiCloudRenderer(ctx, "orange"));
        event.registerEntityRenderer(FxEntityRegistration.FOG_FX.get(), FogRenderer::new);
        event.registerEntityRenderer(FxEntityRegistration.ZETA.get(), BombletRenderer::new);
        event.registerEntityRenderer(FxEntityRegistration.CHOPPER_MINE.get(), EmptyRenderer::new);
        event.registerEntityRenderer(FxEntityRegistration.BURNING_FOEQ.get(), FoeqRenderer::new);
        event.registerEntityRenderer(FxEntityRegistration.EMP_LOGIC.get(), EmptyRenderer::new);
        event.registerEntityRenderer(FxEntityRegistration.ZIRNOX_DEBRIS.get(), ZirnoxDebrisRenderer::new);
        event.registerEntityRenderer(FxEntityRegistration.BUILDING.get(), BuildingRenderer::new);
        event.registerEntityRenderer(FxEntityRegistration.FALLING_BLOCK_NT.get(), FallingBlockRenderer::new);
        event.registerEntityRenderer(FxEntityRegistration.COIN.get(), CoinRenderer::new);
        event.registerEntityRenderer(FxEntityRegistration.DISPERSER.get(), DisperserRenderer::new);
        event.registerEntityRenderer(FxEntityRegistration.COG.get(), CogRenderer::new);
        event.registerEntityRenderer(FxEntityRegistration.SAWBLADE.get(), SawbladeRenderer::new);
        registerItemLike(event, FxEntityRegistration.ITEM_WASTE.get());
        registerItemLike(event, FxEntityRegistration.ITEM_BUOYANT.get());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void registerItemLike(EntityRenderersEvent.RegisterRenderers event, EntityType<? extends ItemEntity> type) {
        event.registerEntityRenderer((EntityType) type, ItemEntityRenderer::new);
    }

    /* ------------------------------------------------------------------ helpers */

    private static void draw(TesrObjMesh mesh, PoseStack pose, MultiBufferSource buffers, ResourceLocation tex, int light) {
        mesh.drawAll(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(tex)), light, OverlayTexture.NO_OVERLAY, -1);
    }

    private static void drawAdditive(TesrObjMesh mesh, PoseStack pose, MultiBufferSource buffers, int color) {
        mesh.drawAll(pose.last(), buffers.getBuffer(TesrBeam.SOLID_TYPE), 0xF000F0, OverlayTexture.NO_OVERLAY, color);
    }

    /* ------------------------------------------------------------------ missiles */

    private static final class MissileRenderer extends EntityRenderer<MissileEntity> {
        private MissileRenderer(EntityRendererProvider.Context context) { super(context); this.shadowRadius = 0F; }

        @Override
        public void render(MissileEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            String profile = entity.getProfile().id();
            String model = "models/missile_v2.obj", texture = "textures/models/missile/missile_v2.png";
            float scale = 1F;
            switch (profile) {
                case "missile_test", "missile_micro", "missile_taint", "missile_bhole", "missile_schrabidium", "missile_emp" -> {
                    model = "models/missile_micro.obj";
                    texture = switch (profile) {
                        case "missile_test" -> "textures/models/missile/missile_test.png";
                        case "missile_taint" -> "textures/models/missile/missile_micro_taint.png";
                        case "missile_bhole" -> "textures/models/missile/missile_micro_bhole.png";
                        case "missile_schrabidium" -> "textures/models/missile/missile_micro_schrab.png";
                        case "missile_emp" -> "textures/models/missile/missile_micro_emp.png";
                        default -> "textures/models/missile/missile_micro.png";
                    };
                }
                case "missile_stealth" -> { model = "models/missile_stealth.obj"; texture = "textures/models/missile/missile_stealth.png"; }
                case "missile_shuttle" -> { model = "models/missileShuttle.obj"; texture = "textures/models/missile/missile_shuttle.png"; }
                case "missile_generic", "missile_incendiary", "missile_cluster", "missile_buster", "missile_decoy" -> {
                    texture = switch (profile) {
                        case "missile_incendiary" -> "textures/models/missile/missile_v2_inc.png";
                        case "missile_cluster" -> "textures/models/missile/missile_v2_cl.png";
                        case "missile_buster" -> "textures/models/missile/missile_v2_bu.png";
                        case "missile_decoy" -> "textures/models/missile/missile_v2_decoy.png";
                        default -> "textures/models/missile/missile_v2.png";
                    };
                }
                case "missile_strong", "missile_incendiary_strong", "missile_cluster_strong", "missile_buster_strong", "missile_emp_strong" -> {
                    model = "models/missile_strong.obj"; scale = 1.5F;
                    texture = switch (profile) {
                        case "missile_incendiary_strong" -> "textures/models/missile/missile_strong_inc.png";
                        case "missile_cluster_strong" -> "textures/models/missile/missile_strong_cl.png";
                        case "missile_buster_strong" -> "textures/models/missile/missile_strong_bu.png";
                        case "missile_emp_strong" -> "textures/models/missile/missile_strong_emp.png";
                        default -> "textures/models/missile/missile_strong.png";
                    };
                }
                case "missile_burst", "missile_inferno", "missile_rain", "missile_drill" -> {
                    model = "models/missile_huge.obj";
                    texture = switch (profile) {
                        case "missile_inferno" -> "textures/models/missile/missile_huge_inc.png";
                        case "missile_rain" -> "textures/models/missile/missile_huge_cl.png";
                        case "missile_drill" -> "textures/models/missile/missile_huge_bu.png";
                        default -> "textures/models/missile/missile_huge.png";
                    };
                }
                case "missile_nuclear", "missile_nuclear_cluster", "missile_volcano", "missile_doomsday", "missile_doomsday_rusted" -> {
                    model = "models/missile_atlas.obj";
                    texture = switch (profile) {
                        case "missile_nuclear_cluster" -> "textures/models/missile/missile_atlas_thermo.png";
                        case "missile_volcano" -> "textures/models/missile/missile_atlas_tectonic.png";
                        case "missile_doomsday" -> "textures/models/missile/missile_atlas_doomsday.png";
                        case "missile_doomsday_rusted" -> "textures/models/missile/missile_atlas_doomsday_weathered.png";
                        default -> "textures/models/missile/missile_atlas_nuclear.png";
                    };
                }
                default -> { }
            }
            pose.pushPose();
            float ry = Mth.lerp(partial, entity.yRotO, entity.getYRot());
            float rx = Mth.lerp(partial, entity.xRotO, entity.getXRot());
            pose.mulPose(Axis.YP.rotationDegrees(ry - 90F));
            pose.mulPose(Axis.ZP.rotationDegrees(rx));
            pose.mulPose(Axis.YP.rotationDegrees(-(ry - 90F)));
            pose.scale(scale, scale, scale);
            draw(TesrObjMesh.get(model), pose, buffers, id(texture), light);
            pose.popPose();
        }

        @Override public ResourceLocation getTextureLocation(MissileEntity entity) { return id("textures/models/missile/missile_v2.png"); }
    }

    private static final class AbmRenderer extends EntityRenderer<AbmMissileEntity> {
        private AbmRenderer(EntityRendererProvider.Context context) { super(context); this.shadowRadius = 0F; }

        @Override
        public void render(AbmMissileEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            float ry = Mth.lerp(partial, entity.yRotO, entity.getYRot());
            float rx = Mth.lerp(partial, entity.xRotO, entity.getXRot());
            pose.mulPose(Axis.YP.rotationDegrees(ry - 90F));
            pose.mulPose(Axis.ZP.rotationDegrees(rx));
            pose.mulPose(Axis.YP.rotationDegrees(-(ry - 90F)));
            draw(TesrObjMesh.get("models/missile_abm.obj"), pose, buffers, id("textures/models/missile/missile_abm.png"), light);
            pose.popPose();
        }

        @Override public ResourceLocation getTextureLocation(AbmMissileEntity entity) { return id("textures/models/missile/missile_abm.png"); }
    }

    /* ------------------------------------------------------------------ Tom / laser / black hole / spear */

    private static final class TomRenderer extends EntityRenderer<TomEntity> {
        private TomRenderer(EntityRendererProvider.Context context) { super(context); this.shadowRadius = 0F; }

        @Override
        public void render(TomEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.translate(0D, -50D, 0D);
            pose.scale(100F, 100F, 100F);
            draw(TesrObjMesh.get("models/weapons/tom_main.obj"), pose, buffers, id("textures/models/weapons/tom_main.png"), light);
            pose.popPose();
        }

        @Override public ResourceLocation getTextureLocation(TomEntity entity) { return id("textures/models/weapons/tom_main.png"); }
    }

    private static final class CloudTomRenderer extends EntityRenderer<CloudTomEntity> {
        private static final ResourceLocation TEX = id("textures/models/explosion/tomblast.png");
        private CloudTomRenderer(EntityRendererProvider.Context context) { super(context); this.shadowRadius = 0F; }

        @Override
        public void render(CloudTomEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            double scale = entity.age + partial;
            int segments = 16;
            float angle = (float) Math.toRadians(360D / segments);
            int height = 20, depth = 20;
            VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(TEX));
            pose.pushPose();
            float movement = -(Minecraft.getInstance().player == null ? 0 : Minecraft.getInstance().player.tickCount + partial) * 0.005F * 10F;
            for (int i = 0; i < segments; i++) {
                for (int j = 0; j < 5; j++) {
                    double mod = 1 - j * 0.025;
                    double h = height + j * 10;
                    double off = 1D / j;
                    double[] v = rotateY(scale, 0, angle * i);
                    double x0 = v[0] * mod, z0 = v[1] * mod;
                    vertex(out, pose, x0, h, z0, 0F, (float) (1F + off + movement), 0x00FFFFFF, light);
                    vertex(out, pose, x0, -depth, z0, 0F, (float) (0F + off + movement), 0xFFFFFFFF, light);
                    double[] v2 = rotateY(v[0], v[1], angle);
                    x0 = v2[0] * mod; z0 = v2[1] * mod;
                    vertex(out, pose, x0, -depth, z0, 1F, (float) (0F + off + movement), 0xFFFFFFFF, light);
                    vertex(out, pose, x0, h, z0, 1F, (float) (1F + off + movement), 0x00FFFFFF, light);
                }
            }
            pose.popPose();
        }

        @Override public ResourceLocation getTextureLocation(CloudTomEntity entity) { return TEX; }
    }

    private static final class OrbitalLaserRenderer extends EntityRenderer<OrbitalLaserEntity> {
        private OrbitalLaserRenderer(EntityRendererProvider.Context context) { super(context); this.shadowRadius = 0F; }

        @Override
        public void render(OrbitalLaserEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            VertexConsumer out = buffers.getBuffer(TesrBeam.SOLID_TYPE);
            pose.pushPose();
            for (int layer = 0; layer < 2; layer++) {
                int color = layer == 0 ? 0xFFFF0000 : 0xFFFFFFFF;
                double radius = layer == 0 ? 0.5D : 0.25D;
                double[] v = {radius, 0D};
                for (int i = 0; i < 8; i++) {
                    double[] n = rotateY(v[0], v[1], Math.PI / 4D);
                    quad(out, pose, v[0], 0D, v[1], n[0], 250D, n[1], color);
                    v = n;
                }
            }
            pose.popPose();
        }

        @Override public ResourceLocation getTextureLocation(OrbitalLaserEntity entity) { return id("textures/models/BlackHole.png"); }
    }

    private static final class BlackHoleRenderer extends EntityRenderer<BlackHoleEntity> {
        private BlackHoleRenderer(EntityRendererProvider.Context context) { super(context); this.shadowRadius = 0F; }

        @Override
        public void render(BlackHoleEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            float size = entity.getHoleSize();
            pose.pushPose();
            pose.scale(size, size, size);
            draw(TesrObjMesh.get("models/Sphere.obj"), pose, buffers, id("textures/models/BlackHole.png"), light);
            /* flattened accretion disc: simplified additive concentric rings using bhole textures' tint */
            int color = entity instanceof VortexEntity ? 0x803898B3 : entity instanceof RagingVortexEntity ? 0x80E8390D : 0x80FFB900;
            VertexConsumer out = buffers.getBuffer(TesrBeam.SOLID_TYPE);
            int count = 16;
            double inner = 0.9D, outer = 3D;
            for (int ring = 0; ring < 3; ring++) {
                double i0 = inner + ring * 0.4, o0 = outer + ring * 0.8;
                double[] a = {i0, 0};
                double[] b = {o0, 0};
                for (int i = 0; i < count; i++) {
                    double[] an = rotateY(a[0], a[1], Math.PI * 2D / count);
                    double[] bn = rotateY(b[0], b[1], Math.PI * 2D / count);
                    vertex(out, pose, a[0], 0, a[1], 0.5F, 0.5F, color, light);
                    vertex(out, pose, b[0], 0, b[1], 1F, 1F, color, light);
                    vertex(out, pose, bn[0], 0, bn[1], 1F, 1F, color, light);
                    vertex(out, pose, an[0], 0, an[1], 0.5F, 0.5F, color, light);
                    a = an; b = bn;
                }
            }
            pose.popPose();
        }

        @Override public ResourceLocation getTextureLocation(BlackHoleEntity entity) { return id("textures/models/BlackHole.png"); }
    }

    private static final class SpearRenderer extends EntityRenderer<SpearEntity> {
        private static final ResourceLocation TEX = id("textures/models/weapons/lance.png");
        private SpearRenderer(EntityRendererProvider.Context context) { super(context); this.shadowRadius = 0F; }

        @Override
        public void render(SpearEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.translate(0D, 15D, 0D);
            pose.mulPose(Axis.XP.rotationDegrees(180F));
            pose.scale(2F, 2F, 2F);
            draw(TesrObjMesh.get("models/weapons/lance.obj"), pose, buffers, TEX, light);
            if (entity.ticksInGround > 0) {
                float intensity = Math.min((entity.ticksInGround + partial) / 200F, 1F);
                VertexConsumer out = buffers.getBuffer(TesrBeam.SOLID_TYPE);
                int color = (Mth.clamp((int) (intensity * intensity * 2F * 255F), 0, 255) << 24) | 0xFF9999;
                Random random = new Random(432L);
                for (int i = 0; i < 16; i++) {
                    float len = (random.nextFloat() * 20F + 5F + 10F) * intensity * intensity;
                    float width = (random.nextFloat() * 2F + 1F + 2F) * intensity * intensity;
                    quad(out, pose, 0, 0, 0, width, len, 0, color);
                    random.nextFloat(); random.nextFloat(); random.nextFloat(); random.nextFloat();
                }
            }
            pose.popPose();
        }

        @Override public ResourceLocation getTextureLocation(SpearEntity entity) { return TEX; }
    }

    /* ------------------------------------------------------------------ cloud billboards */

    private static final class MultiCloudRenderer extends EntityRenderer<ModFxEntity> {
        private final String prefix;
        private MultiCloudRenderer(EntityRendererProvider.Context context, String prefix) { super(context); this.prefix = prefix; this.shadowRadius = 0F; }

        @Override
        public void render(ModFxEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            int max = Math.max(1, entity.maxAge);
            int age = entity.particleAge;
            int frame = 8;
            if (age <= max && age >= max / 8 * 7) frame = 8;
            else if (age < max / 8 * 7 && age >= max / 8 * 6) frame = 7;
            else if (age < max / 8 * 6 && age >= max / 8 * 5) frame = 6;
            else if (age < max / 8 * 5 && age >= max / 8 * 4) frame = 5;
            else if (age < max / 8 * 4 && age >= max / 8 * 3) frame = 4;
            else if (age < max / 8 * 3 && age >= max / 8 * 2) frame = 3;
            else if (age < max / 8 * 2 && age >= max / 8) frame = 2;
            ResourceLocation tex = id("textures/item/" + prefix + frame + ".png");
            VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(tex));
            pose.pushPose();
            pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
            pose.scale(0.5F * 7.5F * 0.5F, 0.5F * 7.5F * 0.5F, 0.5F * 7.5F * 0.5F);
            Random tint = new Random(entity.getId());
            Random rand = new Random(100);
            for (int i = 0; i < 5; i++) {
                double shade = 1D - tint.nextInt(10) * 0.05D;
                int c = 0xFF000000 | ((int) (shade * 255) << 16) | ((int) (shade * 255) << 8) | (int) (shade * 255);
                float dx = (float) ((rand.nextGaussian() - 1D) * 0.15D);
                float dy = (float) ((rand.nextGaussian() - 1D) * 0.15D);
                float dz = (float) ((rand.nextGaussian() - 1D) * 0.15D);
                float size = (float) (rand.nextDouble() * 0.5D + 0.25D);
                pose.pushPose();
                pose.translate(dx, dy, dz);
                pose.scale(size, size, size);
                float s = 0.5F;
                vertex(out, pose, -s, -0.25F, 0F, 0F, 1F, c, 0xF000F0);
                vertex(out, pose, 1F - s, -0.25F, 0F, 1F, 1F, c, 0xF000F0);
                vertex(out, pose, 1F - s, 1F - 0.25F, 0F, 1F, 0F, c, 0xF000F0);
                vertex(out, pose, -s, 1F - 0.25F, 0F, 0F, 0F, c, 0xF000F0);
                pose.popPose();
            }
            pose.popPose();
        }

        @Override public ResourceLocation getTextureLocation(ModFxEntity entity) { return id("textures/item/" + prefix + "1.png"); }
    }

    private static final class FogRenderer extends EntityRenderer<FogFxEntity> {
        private static final ResourceLocation TEX = id("textures/particle/fog.png");
        private FogRenderer(EntityRendererProvider.Context context) { super(context); this.shadowRadius = 0F; }

        @Override
        public void render(FogFxEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            float alpha = (float) Math.sin(entity.particleAge * Math.PI / 400F) * 0.25F;
            if (alpha <= 0F) return;
            int c = ((Mth.clamp((int) (alpha * 255F), 0, 255)) << 24) | 0xD9E680;
            VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(TEX));
            pose.pushPose();
            pose.scale(7.5F, 7.5F, 7.5F);
            Random rand = new Random(50);
            for (int i = 0; i < 25; i++) {
                float dx = (float) ((rand.nextGaussian() - 1D) * 0.5D);
                float dy = (float) ((rand.nextGaussian() - 1D) * 0.15D);
                float dz = (float) ((rand.nextGaussian() - 1D) * 0.5D);
                float size = (float) (rand.nextDouble() * 0.5D + 0.25D);
                pose.pushPose();
                pose.translate(dx, dy, dz);
                pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
                pose.scale(size, size, size);
                vertex(out, pose, -1, -1, 0, 1F, 0F, c, 0xF000F0);
                vertex(out, pose, -1, 1, 0, 0F, 0F, c, 0xF000F0);
                vertex(out, pose, 1, 1, 0, 0F, 1F, c, 0xF000F0);
                vertex(out, pose, 1, -1, 0, 1F, 1F, c, 0xF000F0);
                pose.popPose();
            }
            pose.popPose();
        }

        @Override public ResourceLocation getTextureLocation(FogFxEntity entity) { return TEX; }
    }

    /* ------------------------------------------------------------------ projectiles, debris */

    private static final class BombletRenderer extends EntityRenderer<BombletZetaEntity> {
        private static final ResourceLocation TEX = id("textures/models/bombletZetaTexture.png");
        private BombletRenderer(EntityRendererProvider.Context context) { super(context); this.shadowRadius = 0F; }

        @Override
        public void render(BombletZetaEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            float ry = Mth.lerp(partial, entity.yRotO, entity.getYRot());
            float rx = Mth.lerp(partial, entity.xRotO, entity.getXRot());
            pose.mulPose(Axis.YP.rotationDegrees(ry - 90F));
            pose.mulPose(Axis.ZP.rotationDegrees(rx));
            pose.scale(0.5F, 0.5F, 0.5F);
            draw(TesrObjMesh.get("models/bombletTheta.obj"), pose, buffers, TEX, light);
            pose.popPose();
        }

        @Override public ResourceLocation getTextureLocation(BombletZetaEntity entity) { return TEX; }
    }

    private static final class FoeqRenderer extends EntityRenderer<BurningFoeqEntity> {
        private FoeqRenderer(EntityRendererProvider.Context context) { super(context); this.shadowRadius = 0F; }

        @Override
        public void render(BurningFoeqEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.translate(0D, -75D, 0D);
            float ry = Mth.lerp(partial, entity.yRotO, entity.getYRot());
            float rx = Mth.lerp(partial, entity.xRotO, entity.getXRot());
            pose.mulPose(Axis.YP.rotationDegrees(ry - 90F));
            pose.mulPose(Axis.ZP.rotationDegrees(180F));
            pose.mulPose(Axis.ZP.rotationDegrees(rx));
            draw(TesrObjMesh.get("models/sat_foeq_burning.obj"), pose, buffers, id("textures/models/sat_foeq_burning.png"), light);
            pose.scale(1.15F, 0.75F, 1.15F);
            pose.translate(0D, -0.5D, 0.3D);
            for (int i = 0; i < 6; i++) {
                drawAdditive(TesrObjMesh.get("models/sat_foeq_fire.obj"), pose, buffers, i % 2 == 0 ? 0xFFBF40 : 0xFF4000);
                pose.translate(0D, 1.4D, 0D);
                pose.scale(0.95F, 1.1F, 0.95F);
            }
            pose.popPose();
        }

        @Override public ResourceLocation getTextureLocation(BurningFoeqEntity entity) { return id("textures/models/sat_foeq_burning.png"); }
    }

    private static final class ZirnoxDebrisRenderer extends EntityRenderer<ZirnoxDebrisEntity> {
        private ZirnoxDebrisRenderer(EntityRendererProvider.Context context) { super(context); this.shadowRadius = 0.25F; }

        @Override
        public void render(ZirnoxDebrisEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            String model; String tex;
            switch (entity.getDebrisType()) {
                case ELEMENT -> { model = "models/zirnox/deb_element.obj"; tex = "textures/models/machines/zirnox_deb_element.png"; }
                case SHRAPNEL -> { model = "models/zirnox/deb_shrapnel.obj"; tex = "textures/models/zirnox.png"; }
                case GRAPHITE -> { model = "models/projectiles/deb_graphite.obj"; tex = "textures/block/block_graphite.png"; }
                case CONCRETE -> { model = "models/zirnox/deb_concrete.obj"; tex = "textures/models/zirnox_destroyed.png"; }
                case EXCHANGER -> { model = "models/zirnox/deb_exchanger.obj"; tex = "textures/models/zirnox.png"; }
                default -> { model = "models/zirnox/deb_blank.obj"; tex = "textures/models/zirnox.png"; }
            }
            float rot = Mth.lerp(partial, entity.getLastRot(), entity.getRot());
            pose.pushPose();
            pose.translate(0D, 0.125D, 0D);
            pose.mulPose(Axis.YP.rotationDegrees(entity.getId() % 360));
            pose.mulPose(Axis.ZP.rotationDegrees(rot));
            pose.mulPose(Axis.YP.rotationDegrees(rot));
            draw(TesrObjMesh.get(model), pose, buffers, id(tex), light);
            pose.popPose();
        }

        @Override public ResourceLocation getTextureLocation(ZirnoxDebrisEntity entity) { return id("textures/models/zirnox.png"); }
    }

    private static final class BuildingRenderer extends EntityRenderer<FallingBuildingEntity> {
        private static final ResourceLocation TEX = id("textures/models/weapons/building.png");
        private BuildingRenderer(EntityRendererProvider.Context context) { super(context); this.shadowRadius = 0F; }

        @Override
        public void render(FallingBuildingEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            draw(TesrObjMesh.get("models/weapons/building.obj"), pose, buffers, TEX, light);
        }

        @Override public ResourceLocation getTextureLocation(FallingBuildingEntity entity) { return TEX; }
    }

    private static final class FallingBlockRenderer extends EntityRenderer<FallingBlockNtEntity> {
        private FallingBlockRenderer(EntityRendererProvider.Context context) { super(context); this.shadowRadius = 0.5F; }

        @Override
        public void render(FallingBlockNtEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            var state = entity.getBlockForRender();
            if (state.isAir()) return;
            pose.pushPose();
            pose.translate(-0.5D, 0D, -0.5D);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }

        @Override public ResourceLocation getTextureLocation(FallingBlockNtEntity entity) { return net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS; }
    }

    private static final class CoinRenderer extends EntityRenderer<CoinEntity> {
        private static final ResourceLocation TEX = id("textures/models/trinkets/chip_gold.png");
        private CoinRenderer(EntityRendererProvider.Context context) { super(context); this.shadowRadius = 0F; }

        @Override
        public void render(CoinEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            float ry = Mth.lerp(partial, entity.yRotO, entity.getYRot());
            pose.pushPose();
            pose.mulPose(Axis.YN.rotationDegrees(ry - 90F));
            pose.mulPose(Axis.ZP.rotationDegrees((entity.tickCount + partial) * 45F));
            pose.scale(0.125F, 0.125F, 0.125F);
            draw(TesrObjMesh.get("models/trinkets/chip.obj"), pose, buffers, TEX, light);
            pose.popPose();
        }

        @Override public ResourceLocation getTextureLocation(CoinEntity entity) { return TEX; }
    }

    private static final class DisperserRenderer extends EntityRenderer<DisperserCanisterEntity> {
        private static final ResourceLocation TEX = id("textures/item/disperser_canister.png");
        private DisperserRenderer(EntityRendererProvider.Context context) { super(context); this.shadowRadius = 0.1F; }

        @Override
        public void render(DisperserCanisterEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(TEX));
            pose.pushPose();
            pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
            pose.scale(0.5F, 0.5F, 0.5F);
            vertex(out, pose, -0.5F, -0.25F, 0F, 0F, 1F, -1, 0xF000F0);
            vertex(out, pose, 0.5F, -0.25F, 0F, 1F, 1F, -1, 0xF000F0);
            vertex(out, pose, 0.5F, 0.75F, 0F, 1F, 0F, -1, 0xF000F0);
            vertex(out, pose, -0.5F, 0.75F, 0F, 0F, 0F, -1, 0xF000F0);
            pose.popPose();
        }

        @Override public ResourceLocation getTextureLocation(DisperserCanisterEntity entity) { return TEX; }
    }

    private static final class CogRenderer extends EntityRenderer<CogEntity> {
        private static final ResourceLocation TEX = id("textures/models/machines/stirling.png");
        private static final ResourceLocation TEX_STEEL = id("textures/models/machines/stirling_steel.png");
        private CogRenderer(EntityRendererProvider.Context context) { super(context); this.shadowRadius = 0F; }

        @Override
        public void render(CogEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            int orientation = entity.getOrientation();
            pose.pushPose();
            switch (orientation % 6) {
                case 5 -> pose.mulPose(Axis.YP.rotationDegrees(90F));
                case 2 -> pose.mulPose(Axis.YP.rotationDegrees(180F));
                case 4 -> pose.mulPose(Axis.YP.rotationDegrees(270F));
                default -> { }
            }
            pose.translate(0D, 0D, -1D);
            if (orientation < 6) {
                pose.mulPose(Axis.ZN.rotationDegrees((float) (System.currentTimeMillis() % (360 * 3) / 3D)));
            }
            pose.translate(0D, -1.375D, 0D);
            draw(TesrObjMesh.get("models/block/powergen2/stirling.obj"), pose, buffers, entity.getMeta() == 0 ? TEX : TEX_STEEL, light);
            pose.popPose();
        }

        @Override public ResourceLocation getTextureLocation(CogEntity entity) { return TEX; }
    }

    private static final class SawbladeRenderer extends EntityRenderer<SawbladeEntity> {
        private static final ResourceLocation TEX = id("textures/models/machines/sawmill.png");
        private SawbladeRenderer(EntityRendererProvider.Context context) { super(context); this.shadowRadius = 0F; }

        @Override
        public void render(SawbladeEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            int orientation = entity.getOrientation();
            pose.pushPose();
            switch (orientation % 6) {
                case 5 -> pose.mulPose(Axis.YP.rotationDegrees(90F));
                case 2 -> pose.mulPose(Axis.YP.rotationDegrees(180F));
                case 4 -> pose.mulPose(Axis.YP.rotationDegrees(270F));
                default -> { }
            }
            pose.translate(0D, 0D, -1D);
            if (orientation < 6) {
                pose.mulPose(Axis.ZN.rotationDegrees((float) (System.currentTimeMillis() % (360 * 5) / 3D)));
            }
            pose.translate(0D, -1.375D, 0D);
            draw(TesrObjMesh.get("models/machines/sawmill.obj"), pose, buffers, TEX, light);
            pose.popPose();
        }

        @Override public ResourceLocation getTextureLocation(SawbladeEntity entity) { return TEX; }
    }

    private static final class EmptyRenderer<T extends net.minecraft.world.entity.Entity> extends EntityRenderer<T> {
        private EmptyRenderer(EntityRendererProvider.Context context) { super(context); this.shadowRadius = 0F; }
        @Override public void render(T entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) { }
        @Override public ResourceLocation getTextureLocation(T entity) { return id("textures/models/BlackHole.png"); }
    }

    /* ------------------------------------------------------------------ vertex helpers */

    private static double[] rotateY(double x, double z, double radians) {
        double cos = Math.cos(radians), sin = Math.sin(radians);
        return new double[]{x * cos + z * sin, z * cos - x * sin};
    }

    private static void vertex(VertexConsumer out, PoseStack pose, double x, double y, double z, float u, float v, int color, int light) {
        out.vertex(pose.last().pose(), (float) x, (float) y, (float) z).color(color)
                .uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.last().normal(), 0F, 1F, 0F).endVertex();
    }

    private static void quad(VertexConsumer out, PoseStack pose, double x0, double y0, double z0,
            double x1, double y1, double z1, int color) {
        vertex(out, pose, x0, y0, z0, 0F, 0F, color, 0xF000F0);
        vertex(out, pose, x0, y1, z0, 0F, 1F, color, 0xF000F0);
        vertex(out, pose, x1, y1, z1, 1F, 1F, color, 0xF000F0);
        vertex(out, pose, x1, y0, z1, 1F, 0F, color, 0xF000F0);
    }
}
