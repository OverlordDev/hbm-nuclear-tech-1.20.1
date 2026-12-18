package com.hbm.port.entity.mob.client;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.mob.EntityCyberCrab;
import com.hbm.port.entity.mob.EntityTaintCrab;
import com.hbm.port.entity.mob.EntityTeslaCrab;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Ports of {@code RenderTeslaCrab} and {@code RenderTaintCrab} (the cyber crab uses the box
 * model in {@code RenderCyberCrab}).
 *
 * <p>The OBJ pose is reproduced transform for transform from {@code ModelTeslaCrab} /
 * {@code ModelTaintCrab}: the 180 degree Z flip and -1.5 Y lift, the walk swing
 * {@code -(cos(limbSwing * 1.3324) * 0.4) * limbSwingAmount * 57.3} applied against the Y axis
 * between the Body/Front/Back (tesla) and Body/Legs1/Legs2 (taint) groups, plus the taint
 * model's 90 degree turn about -Y. The zap beams ({@code BeamPronter}) have no ported
 * equivalent and the server-side target list is not synced to the client, so no beams are drawn;
 * this matches the original client behaviour, where the list was likewise only filled by the
 * server-side zap call.</p>
 */
final class MobCrabRenderers {
    private MobCrabRenderers() { }

    static float swingTurn(float limbSwing, float limbSwingAmount) {
        return -(Mth.cos(limbSwing * 0.6662F * 2.0F + 0.0F) * 0.4F) * limbSwingAmount * 57.3F;
    }

    /** {@code RenderTeslaCrab} with {@code ModelTeslaCrab}. */
    static final class Tesla extends EntityRenderer<EntityTeslaCrab> {
        private static final ResourceLocation TEX =
                new ResourceLocation(HbmPort.MOD_ID, "textures/entity/teslacrab.png");
        private static MobObjMesh mesh;

        Tesla(EntityRendererProvider.Context context) {
            super(context);
            this.shadowRadius = 0F;
        }

        private static MobObjMesh mesh() {
            if (mesh == null) mesh = MobObjMesh.load("models/mobs/teslacrab.obj");
            return mesh;
        }

        @Override
        public ResourceLocation getTextureLocation(EntityTeslaCrab crab) {
            return TEX;
        }

        @Override
        public void render(EntityTeslaCrab crab, float yaw, float partial, PoseStack poses,
                           MultiBufferSource buffers, int light) {
            poses.pushPose();
            // RenderLiving wrapper of the original: body yaw, scale(-1, -1, 1) and the 1.5078125 drop.
            poses.mulPose(Axis.YP.rotationDegrees(180F - net.minecraft.util.Mth.rotLerp(partial, crab.yBodyRotO, crab.yBodyRot)));
            poses.scale(-1F, -1F, 1F);
            poses.translate(0, -1.5078125F, 0);
            poses.mulPose(Axis.ZP.rotationDegrees(180F));
            poses.translate(0, -1.5F, 0);
            float rot = swingTurn(crab.walkAnimation.position(), crab.walkAnimation.speed());
            var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX));
            MobObjMesh mesh = mesh();
            mesh.draw("Body", poses.last(), buffer, light, 0, -1);
            poses.pushPose();
            poses.mulPose(Axis.YP.rotationDegrees(rot));
            mesh.draw("Front", poses.last(), buffer, light, 0, -1);
            poses.popPose();
            poses.pushPose();
            poses.mulPose(Axis.YN.rotationDegrees(rot));
            mesh.draw("Back", poses.last(), buffer, light, 0, -1);
            poses.popPose();
            poses.popPose();
            super.render(crab, yaw, partial, poses, buffers, light);
        }
    }

    /** {@code RenderTaintCrab} with {@code ModelTaintCrab}. */
    static final class Taint extends EntityRenderer<EntityTaintCrab> {
        private static final ResourceLocation TEX =
                new ResourceLocation(HbmPort.MOD_ID, "textures/entity/taintcrab.png");
        private static MobObjMesh mesh;

        Taint(EntityRendererProvider.Context context) {
            super(context);
            this.shadowRadius = 0F;
        }

        private static MobObjMesh mesh() {
            if (mesh == null) mesh = MobObjMesh.load("models/mobs/taintcrab.obj");
            return mesh;
        }

        @Override
        public ResourceLocation getTextureLocation(EntityTaintCrab crab) {
            return TEX;
        }

        @Override
        public void render(EntityTaintCrab crab, float yaw, float partial, PoseStack poses,
                           MultiBufferSource buffers, int light) {
            poses.pushPose();
            // RenderLiving wrapper of the original: body yaw, scale(-1, -1, 1) and the 1.5078125 drop.
            poses.mulPose(Axis.YP.rotationDegrees(180F - net.minecraft.util.Mth.rotLerp(partial, crab.yBodyRotO, crab.yBodyRot)));
            poses.scale(-1F, -1F, 1F);
            poses.translate(0, -1.5078125F, 0);
            poses.mulPose(Axis.YN.rotationDegrees(90F));
            poses.mulPose(Axis.ZP.rotationDegrees(180F));
            poses.translate(0, -1.5F, 0);
            float rot = swingTurn(crab.walkAnimation.position(), crab.walkAnimation.speed());
            var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX));
            MobObjMesh mesh = mesh();
            mesh.draw("Body", poses.last(), buffer, light, 0, -1);
            poses.pushPose();
            poses.mulPose(Axis.YP.rotationDegrees(rot));
            mesh.draw("Legs1", poses.last(), buffer, light, 0, -1);
            poses.popPose();
            poses.pushPose();
            poses.mulPose(Axis.YN.rotationDegrees(rot));
            mesh.draw("Legs2", poses.last(), buffer, light, 0, -1);
            poses.popPose();
            poses.popPose();
            super.render(crab, yaw, partial, poses, buffers, light);
        }
    }

    /** {@code RenderCyberCrab}: the box model, shadow size 1.0 with opacity 0 in the original. */
    static final class Cyber extends net.minecraft.client.renderer.entity.LivingEntityRenderer<
            EntityCyberCrab, CrabModel> {
        private static final ResourceLocation TEX =
                new ResourceLocation(HbmPort.MOD_ID, "textures/entity/crab.png");

        Cyber(EntityRendererProvider.Context context) {
            super(context, new CrabModel(context.bakeLayer(MobClient.CRAB_LAYER)), 1.0F);
            // Original shadowOpaque 0.0F: no shadow.
            this.shadowRadius = 0F;
        }

        @Override
        public ResourceLocation getTextureLocation(EntityCyberCrab crab) {
            return TEX;
        }
    }
}
