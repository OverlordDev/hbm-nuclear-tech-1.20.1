package com.hbm.port.entity.mob.client;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.mob.botprime.EntityBOTPrimeBody;
import com.hbm.port.entity.mob.botprime.EntityBOTPrimeHead;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * Ports of {@code RenderWormHead} and {@code RenderWormBody}: the single-group OBJ meshes
 * ({@code bot_prime_head.obj} / {@code bot_prime_body.obj}, group {@code Cylinder}) with the
 * {@code mark_zero_*.png} skins, yaw - 90 about Y and pitch - 90 about Z, no culling and no
 * shadow.
 *
 * <p>Substitutions: the boss bar the head renderer sets through {@code BossStatus} is not
 * ported (no boss event exists on the entity), and the GL smooth-shading toggle has no 1.20.1
 * equivalent.</p>
 */
final class RenderWorm {
    private RenderWorm() { }

    private static void orient(Entity entity, PoseStack poses, float partial) {
        float yaw = Mth.rotLerp(partial, entity.yRotO, entity.getYRot());
        float pitch = Mth.rotLerp(partial, entity.xRotO, entity.getXRot());
        poses.mulPose(Axis.YP.rotationDegrees(yaw - 90.0F));
        poses.mulPose(Axis.ZP.rotationDegrees(pitch - 90.0F));
    }

    /** {@code RenderWormHead}. */
    static final class Head extends EntityRenderer<EntityBOTPrimeHead> {
        private static final ResourceLocation TEX =
                new ResourceLocation(HbmPort.MOD_ID, "textures/entity/mark_zero_head.png");
        private static MobObjMesh mesh;

        Head(EntityRendererProvider.Context context) {
            super(context);
            this.shadowRadius = 0F;
        }

        private static MobObjMesh mesh() {
            if (mesh == null) mesh = MobObjMesh.load("models/mobs/bot_prime_head.obj");
            return mesh;
        }

        @Override
        public ResourceLocation getTextureLocation(EntityBOTPrimeHead head) {
            return TEX;
        }

        @Override
        public void render(EntityBOTPrimeHead head, float yaw, float partial, PoseStack poses,
                           MultiBufferSource buffers, int light) {
            poses.pushPose();
            orient(head, poses, partial);
            var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX));
            mesh().draw("Cylinder", poses.last(), buffer, light, 0, -1);
            poses.popPose();
            super.render(head, yaw, partial, poses, buffers, light);
        }
    }

    /** {@code RenderWormBody}. */
    static final class Body extends EntityRenderer<EntityBOTPrimeBody> {
        private static final ResourceLocation TEX =
                new ResourceLocation(HbmPort.MOD_ID, "textures/entity/mark_zero_body.png");
        private static MobObjMesh mesh;

        Body(EntityRendererProvider.Context context) {
            super(context);
            this.shadowRadius = 0F;
        }

        private static MobObjMesh mesh() {
            if (mesh == null) mesh = MobObjMesh.load("models/mobs/bot_prime_body.obj");
            return mesh;
        }

        @Override
        public ResourceLocation getTextureLocation(EntityBOTPrimeBody body) {
            return TEX;
        }

        @Override
        public void render(EntityBOTPrimeBody body, float yaw, float partial, PoseStack poses,
                           MultiBufferSource buffers, int light) {
            poses.pushPose();
            orient(body, poses, partial);
            var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX));
            mesh().draw("Cylinder", poses.last(), buffer, light, 0, -1);
            poses.popPose();
            super.render(body, yaw, partial, poses, buffers, light);
        }
    }
}
