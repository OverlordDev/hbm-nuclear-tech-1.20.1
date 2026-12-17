package com.hbm.port.client.tesr;

import com.hbm.port.HbmPort;
import com.hbm.port.block.bomb.ExplosivesRegistration;
import com.hbm.port.nuke.NukeTorex;
import com.hbm.port.weapon.BeamBulletEntity;
import com.hbm.port.weapon.grenade.EntityGrenadeUniversal;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Renderers for the entity types that had none. 1.20.1 throws a NullPointerException as soon as
 * an entity without a renderer is tracked by the client, so every registered type needs one.
 * These are deliberately simple stand-ins for the original effects: tracers for projectiles,
 * existing OBJ models for rockets and shells, vanilla particles for gas and fire, and nothing
 * for logic entities.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FallbackEntityRenderers {
    private FallbackEntityRenderers() { }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, path);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        for (String logic : new String[] {"entity_nuke_mk3", "entity_balefire", "entity_nuke_mk5",
                "entity_fallout", "entity_waypoint"}) {
            add(event, logic, InvisibleRenderer::new);
        }
        add(event, "entity_fire_lingering", context -> new ParticleRenderer(context, ParticleTypes.FLAME));
        add(event, "entity_mist", context -> new ParticleRenderer(context, dust(0.45F, 0.85F, 0.15F)));
        add(event, "entity_chlorine_mist", context -> new ParticleRenderer(context, dust(0.75F, 0.80F, 0.25F)));
        add(event, "entity_phosgene_mist", context -> new ParticleRenderer(context, dust(0.75F, 0.75F, 0.70F)));
        add(event, "entity_mustard_mist", context -> new ParticleRenderer(context, dust(0.70F, 0.55F, 0.10F)));

        add(event, "entity_bullet_mk4", context -> new TracerRenderer(context, 0xFFD070, 1.5F, 0.025F));
        add(event, "grenade_pellet", context -> new TracerRenderer(context, 0xB0B0B0, 0.4F, 0.05F));
        add(event, "legacy3_shrapnel", context -> new TracerRenderer(context, 0xFF8030, 0.6F, 0.07F));
        add(event, "entity_chemthrower_splash", context -> new TracerRenderer(context, 0x80FF40, 0.6F, 0.10F));
        add(event, "entity_acid_bomb", context -> new TracerRenderer(context, 0x60FF20, 0.8F, 0.22F));
        add(event, "entity_waste_pearl", context -> new TracerRenderer(context, 0xB0FF40, 0.3F, 0.18F));
        add(event, "b92_beam", context -> new TracerRenderer(context, 0x40E0FF, 4.0F, 0.08F));
        add(event, "entity_beam_mk4", BeamRenderer::new);
        add(event, "entity_laser_blast", ColumnRenderer::new);

        add(event, "entity_rocket_mk4", context -> new ObjRenderer(context, "models/missile_micro.obj",
                "textures/models/missile/missile_micro.png", 0.25F));
        add(event, "entity_artillery_shell", context -> new ObjRenderer(context, "models/missile_micro.obj",
                "textures/models/missile/missile_micro.png", 0.35F));
        add(event, "entity_artillery_rocket", context -> new ObjRenderer(context, "models/missile_micro.obj",
                "textures/models/missile/missile_micro.png", 0.6F));
        add(event, "entity_missile_cluster", context -> new ObjRenderer(context, "models/missile_micro.obj",
                "textures/models/missile/missile_micro.png", 0.2F));
        add(event, "entity_custom_missile", context -> new ObjRenderer(context, "models/missile_strong.obj",
                "textures/models/missile/missile_strong.png", 1.5F));
        add(event, "entity_miner_lander", context -> new ObjRenderer(context, "models/missile_v2.obj",
                "textures/models/missile/missile_v2.png", 1F));

        add(event, "entity_grenade_universal", context -> new StackRenderer(context,
                entity -> ((EntityGrenadeUniversal) entity).getGrenadeItem()));
        add(event, "entity_grenade_bouncy_generic", context -> new StackRenderer(context,
                entity -> new ItemStack(ExplosivesRegistration.DYNAMITE_ITEM.get())));

        add(event, "entity_effect_torex", CloudRenderer::new);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void add(EntityRenderersEvent.RegisterRenderers event, String path,
            EntityRendererProvider<Entity> provider) {
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(id(path));
        if (type == null) throw new IllegalStateException("No entity type hbm:" + path);
        event.registerEntityRenderer((EntityType) type, (EntityRendererProvider) provider);
    }

    private static ParticleOptions dust(float r, float g, float b) {
        return new DustParticleOptions(new Vector3f(r, g, b), 4F);
    }

    /** Direction of travel; falls back to the entity's rotation when it is not moving. */
    private static Vec3 heading(Entity entity) {
        Vec3 motion = entity.getDeltaMovement();
        if (motion.lengthSqr() > 1.0E-6D) return motion.normalize();
        return Vec3.directionFromRotation(entity.getXRot(), entity.getYRot());
    }

    private static class Base extends EntityRenderer<Entity> {
        Base(EntityRendererProvider.Context context) {
            super(context);
            this.shadowRadius = 0F;
        }

        @Override
        public ResourceLocation getTextureLocation(Entity entity) {
            return id("textures/particle/fog.png");
        }
    }

    private static final class InvisibleRenderer extends Base {
        InvisibleRenderer(EntityRendererProvider.Context context) {
            super(context);
        }
    }

    private static final class ParticleRenderer extends Base {
        private final ParticleOptions particle;
        private final Map<Entity, Integer> lastTick = new WeakHashMap<>();

        ParticleRenderer(EntityRendererProvider.Context context, ParticleOptions particle) {
            super(context);
            this.particle = particle;
        }

        @Override
        public void render(Entity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            Integer last = this.lastTick.put(entity, entity.tickCount);
            if ((last != null && last == entity.tickCount) || Minecraft.getInstance().isPaused()) return;
            AABB box = entity.getBoundingBox();
            var random = entity.level().random;
            int count = Mth.clamp((int) (box.getXsize() * box.getZsize() / 2D), 1, 12);
            for (int i = 0; i < count; i++) {
                entity.level().addParticle(this.particle,
                        Mth.lerp(random.nextDouble(), box.minX, box.maxX),
                        Mth.lerp(random.nextDouble(), box.minY, box.maxY),
                        Mth.lerp(random.nextDouble(), box.minZ, box.maxZ), 0D, 0.01D, 0D);
            }
        }
    }

    /** Two crossed additive quads from {@code from} to {@code to}, relative to the entity origin. */
    private static void streak(PoseStack pose, MultiBufferSource buffers, Vec3 from, Vec3 to, float width, int rgb) {
        Vec3 axis = to.subtract(from);
        if (axis.lengthSqr() < 1.0E-8D) return;
        Vec3 dir = axis.normalize();
        Vec3 helper = Math.abs(dir.y) > 0.95D ? new Vec3(1D, 0D, 0D) : new Vec3(0D, 1D, 0D);
        Vec3 a = dir.cross(helper).normalize().scale(width);
        Vec3 b = dir.cross(a).normalize().scale(width);
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        Matrix4f matrix = pose.last().pose();
        for (Vec3 side : new Vec3[] {a, b}) {
            Vec3[] corners = {from.subtract(side), from.add(side), to.add(side), to.subtract(side)};
            for (int i = 0; i < 4; i++) vertex(out, matrix, corners[i], rgb);
            for (int i = 3; i >= 0; i--) vertex(out, matrix, corners[i], rgb);
        }
    }

    private static void vertex(VertexConsumer out, Matrix4f matrix, Vec3 at, int rgb) {
        out.vertex(matrix, (float) at.x, (float) at.y, (float) at.z)
                .color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 200).endVertex();
    }

    private static final class TracerRenderer extends Base {
        private final int rgb;
        private final float length;
        private final float width;

        TracerRenderer(EntityRendererProvider.Context context, int rgb, float length, float width) {
            super(context);
            this.rgb = rgb;
            this.length = length;
            this.width = width;
        }

        @Override
        public void render(Entity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            Vec3 dir = heading(entity);
            streak(pose, buffers, dir.scale(-this.length / 2F), dir.scale(this.length / 2F), this.width, this.rgb);
        }
    }

    private static final class BeamRenderer extends Base {
        BeamRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public boolean shouldRender(Entity entity, Frustum frustum, double x, double y, double z) {
            return true;
        }

        @Override
        public void render(Entity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            float length = ((BeamBulletEntity) entity).getBeamLength();
            if (length <= 0F) return;
            Vec3 to = Vec3.directionFromRotation(entity.getXRot(), entity.getYRot()).scale(length);
            streak(pose, buffers, Vec3.ZERO, to, 0.06F, 0x80D0FF);
        }
    }

    private static final class ColumnRenderer extends Base {
        ColumnRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public boolean shouldRender(Entity entity, Frustum frustum, double x, double y, double z) {
            return true;
        }

        @Override
        public void render(Entity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            streak(pose, buffers, Vec3.ZERO, new Vec3(0D, 250D, 0D), 1.5F, 0xFF4030);
        }
    }

    private static final class ObjRenderer extends Base {
        private final String model;
        private final ResourceLocation texture;
        private final float scale;

        ObjRenderer(EntityRendererProvider.Context context, String model, String texture, float scale) {
            super(context);
            this.model = model;
            this.texture = id(texture);
            this.scale = scale;
        }

        @Override
        public void render(Entity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            Vec3 motion = entity.getDeltaMovement();
            Vec3 dir = motion.lengthSqr() > 1.0E-6D ? motion.normalize() : new Vec3(0D, 1D, 0D);
            pose.pushPose();
            pose.mulPose(new Quaternionf().rotationTo(0F, 1F, 0F, (float) dir.x, (float) dir.y, (float) dir.z));
            pose.scale(this.scale, this.scale, this.scale);
            TesrObjMesh.get(this.model).drawAll(pose.last(),
                    buffers.getBuffer(RenderType.entityCutoutNoCull(this.texture)), light, OverlayTexture.NO_OVERLAY, -1);
            pose.popPose();
        }
    }

    private static final class StackRenderer extends Base {
        private final Function<Entity, ItemStack> stack;

        StackRenderer(EntityRendererProvider.Context context, Function<Entity, ItemStack> stack) {
            super(context);
            this.stack = stack;
        }

        @Override
        public void render(Entity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            ItemStack item = this.stack.apply(entity);
            if (item.isEmpty()) return;
            pose.pushPose();
            pose.translate(0D, 0.15D, 0D);
            pose.mulPose(Axis.YP.rotationDegrees((entity.tickCount + partial) * 12F));
            pose.scale(0.6F, 0.6F, 0.6F);
            Minecraft.getInstance().getItemRenderer().renderStatic(item, ItemDisplayContext.GROUND, light,
                    OverlayTexture.NO_OVERLAY, pose, buffers, entity.level(), entity.getId());
            pose.popPose();
        }
    }

    /** Mushroom cloud: a rising stem and a spreading cap built from camera-facing fog puffs. */
    private static final class CloudRenderer extends Base {
        private static final ResourceLocation FOG = id("textures/particle/fog.png");

        CloudRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public boolean shouldRender(Entity entity, Frustum frustum, double x, double y, double z) {
            return true;
        }

        @Override
        public void render(Entity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            NukeTorex cloud = (NukeTorex) entity;
            float scale = cloud.getScale();
            float age = entity.tickCount + partial;
            float life = Mth.clamp(age / cloud.getMaxAge(), 0F, 1F);
            float rise = 1F - (float) Math.exp(-age / 160F);
            float height = 75F * scale * rise;
            float cap = 12F * scale + 30F * scale * rise;
            float heat = (float) Math.exp(-age / 110F);
            boolean bale = cloud.getTorexType() == NukeTorex.TYPE_BALE;
            float r = Mth.lerp(heat, 0.34F, bale ? 0.45F : 1.0F);
            float g = Mth.lerp(heat, 0.32F, bale ? 1.0F : 0.55F);
            float b = Mth.lerp(heat, 0.30F, 0.12F);
            float alpha = 0.85F * (1F - life * life);
            VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(FOG));
            Quaternionf camera = this.entityRenderDispatcher.cameraOrientation();
            Random random = new Random(entity.getId());
            for (int i = 0; i < 260; i++) {
                double angle = random.nextDouble() * Math.PI * 2D + age * 0.002D;
                float x, y, z, size;
                if (i < 90) {
                    float t = random.nextFloat();
                    float radius = (4F + 5F * random.nextFloat()) * scale * (1.3F - 0.6F * t);
                    x = (float) Math.cos(angle) * radius;
                    z = (float) Math.sin(angle) * radius;
                    y = height * t;
                    size = 9F * scale;
                } else {
                    double roll = random.nextDouble() * Math.PI * 2D + age * 0.01D;
                    float tube = cap * 0.42F * (0.35F + 0.65F * random.nextFloat());
                    float ring = cap * 0.62F + (float) Math.cos(roll) * tube;
                    x = (float) Math.cos(angle) * ring;
                    z = (float) Math.sin(angle) * ring;
                    y = height + (float) Math.sin(roll) * tube * 0.75F;
                    size = 13F * scale;
                }
                float shade = 0.75F + 0.25F * random.nextFloat();
                pose.pushPose();
                pose.translate(x, y, z);
                pose.mulPose(camera);
                var last = pose.last();
                puff(out, last, -size, -size, 0F, 1F, r * shade, g * shade, b * shade, alpha);
                puff(out, last, size, -size, 1F, 1F, r * shade, g * shade, b * shade, alpha);
                puff(out, last, size, size, 1F, 0F, r * shade, g * shade, b * shade, alpha);
                puff(out, last, -size, size, 0F, 0F, r * shade, g * shade, b * shade, alpha);
                pose.popPose();
            }
        }

        private static void puff(VertexConsumer out, PoseStack.Pose pose, float x, float y, float u, float v,
                float r, float g, float b, float a) {
            out.vertex(pose.pose(), x, y, 0F).color(r, g, b, a).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(15728880).normal(pose.normal(), 0F, 1F, 0F).endVertex();
        }
    }
}
