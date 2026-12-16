package com.hbm.port.entity.mob2.client;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.mob2.EntityHunterChopper;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Port of {@code com.hbm.render.entity.mob.RenderHunterChopper} with the 48-part box model. */
public class RenderHunterChopper extends EntityRenderer<EntityHunterChopper> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(HbmPort.MOD_ID, "textures/entity/chopper.png");
    private final HunterChopperModel model;

    public RenderHunterChopper(EntityRendererProvider.Context context) {
        super(context);
        this.model = new HunterChopperModel(context.bakeLayer(Mob2Client.HUNTER_CHOPPER_LAYER));
        this.shadowRadius = 0F;
    }

    @Override
    public ResourceLocation getTextureLocation(EntityHunterChopper entity) {
        return TEXTURE;
    }

    @Override
    public void render(EntityHunterChopper chopper, float yaw, float partial, PoseStack poses,
                       MultiBufferSource buffers, int light) {
        poses.pushPose();
        poses.translate(0.0F, 2.75F, 0.0F);
        poses.scale(4.0F, 4.0F, 4.0F);
        poses.mulPose(Axis.XP.rotationDegrees(180.0F));
        float f = Mth.rotLerp(partial, chopper.yRotO, chopper.getYRot());
        float p = Mth.rotLerp(partial, chopper.xRotO, chopper.getXRot());
        poses.mulPose(Axis.YP.rotationDegrees(f - 90.0F));
        poses.mulPose(Axis.ZP.rotationDegrees(p));
        var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        this.model.renderAll(poses, buffer, light,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
        poses.popPose();
        super.render(chopper, yaw, partial, poses, buffers, light);
    }
}
