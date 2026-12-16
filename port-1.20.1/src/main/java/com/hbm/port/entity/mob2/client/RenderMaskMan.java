package com.hbm.port.entity.mob2.client;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.mob2.EntityMaskMan;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Port of {@code com.hbm.render.entity.mob.RenderMaskMan} with {@code ModelMaskMan}. */
public class RenderMaskMan extends EntityRenderer<EntityMaskMan> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(HbmPort.MOD_ID, "textures/entity/maskman.png");
    private static final ResourceLocation IOU =
            new ResourceLocation(HbmPort.MOD_ID, "textures/entity/iou.png");
    private static Mob2ObjMesh mesh;

    public RenderMaskMan(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 1.0F;
    }

    private static Mob2ObjMesh mesh() {
        if (mesh == null) mesh = Mob2ObjMesh.load("models/mobs/maskman.obj");
        return mesh;
    }

    @Override
    public ResourceLocation getTextureLocation(EntityMaskMan entity) {
        return TEXTURE;
    }

    @Override
    public void render(EntityMaskMan man, float yaw, float partial, PoseStack poses,
                       MultiBufferSource buffers, int light) {
        poses.pushPose();
        poses.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partial, man.yBodyRotO, man.yBodyRot)));
        poses.scale(-1.0F, -1.0F, 1.0F);
        poses.translate(0.0F, -1.5F, 0.0F);
        poses.mulPose(Axis.XP.rotationDegrees(180.0F));
        poses.translate(0.0F, -1.5F, 0.0F);
        poses.mulPose(Axis.YP.rotationDegrees(-90.0F));

        float limbSwing = man.walkAnimation.position();
        float limbSwingAmount = man.walkAnimation.speed();
        float f7 = limbSwing - limbSwingAmount * (1.0F - partial);
        float f6 = (limbSwingAmount + partial * limbSwingAmount) * 0.5F;
        double swing = Math.toDegrees(Mth.cos(f7 / 2.0F + (float) Math.PI) * 1.4F * f6);
        poses.mulPose(Axis.XP.rotationDegrees((float) (swing * -0.1D)));

        var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        int overlay = net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;
        Mob2ObjMesh mesh = mesh();
        mesh.draw("Torso", poses.last(), buffer, light, overlay, 0xFFFFFFFF);

        poses.pushPose();
        poses.translate(-0.5F, 1.75F, -0.5F);
        poses.mulPose(Axis.ZP.rotationDegrees((float) swing));
        mesh.draw("LLeg", poses.last(), buffer, light, overlay, 0xFFFFFFFF);
        poses.popPose();

        poses.pushPose();
        poses.translate(-0.5F, 1.75F, 0.5F);
        poses.mulPose(Axis.ZP.rotationDegrees((float) -swing));
        mesh.draw("RLeg", poses.last(), buffer, light, overlay, 0xFFFFFFFF);
        poses.popPose();

        poses.pushPose();
        poses.translate(-0.5F, 3.75F, -1.5F);
        poses.mulPose(Axis.ZP.rotationDegrees((float) (swing * 0.25D)));
        mesh.draw("LArm", poses.last(), buffer, light, overlay, 0xFFFFFFFF);
        poses.popPose();

        poses.pushPose();
        poses.translate(-0.5F, 3.75F, 1.5F);
        poses.mulPose(Axis.ZP.rotationDegrees((float) (swing * -0.25D)));
        mesh.draw("RArm", poses.last(), buffer, light, overlay, 0xFFFFFFFF);
        poses.popPose();

        poses.pushPose();
        poses.translate(0.5F, 4.0F, 0.0F);
        float headYaw = Mth.clamp(Mth.wrapDegrees(man.getYHeadRot() - man.yBodyRot), -75F, 75F);
        poses.mulPose(Axis.YP.rotationDegrees(-headYaw));
        if (man.getHealth() >= man.getMaxHealth() / 2.0F) {
            mesh.draw("Head", poses.last(), buffer, light, overlay, 0xFFFFFFFF);
        } else {
            mesh.draw("Skull", poses.last(), buffer, light, overlay, 0xFFFFFFFF);
            var iouBuffer = buffers.getBuffer(RenderType.entityCutoutNoCull(IOU));
            mesh.draw("IOU", poses.last(), iouBuffer, light, overlay, 0xFFFFFFFF);
        }
        poses.popPose();
        poses.popPose();
        super.render(man, yaw, partial, poses, buffers, light);
    }
}
