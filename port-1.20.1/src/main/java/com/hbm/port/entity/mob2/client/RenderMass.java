package com.hbm.port.entity.mob2.client;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.mob2.EntityMass;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code com.hbm.render.entity.mob.RenderMass}: 250 OBJ fragments from {@code mass.obj}. */
public class RenderMass extends EntityRenderer<EntityMass> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(HbmPort.MOD_ID, "textures/entity/mass.png");
    private static Mob2ObjMesh mesh;

    public RenderMass(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0F;
    }

    private static Mob2ObjMesh mesh() {
        if (mesh == null) mesh = Mob2ObjMesh.load("models/mobs/mass.obj");
        return mesh;
    }

    @Override
    public ResourceLocation getTextureLocation(EntityMass entity) {
        return TEXTURE;
    }

    @Override
    public void render(EntityMass mass, float yaw, float partial, PoseStack poses,
                       MultiBufferSource buffers, int light) {
        poses.pushPose();
        poses.translate(0.0D, 1.5D, 0.0D);
        Mob2ObjMesh obj = mesh();
        var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        int overlay = net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;
        for (EntityMass.MassFragment frag : mass.frags) {
            poses.pushPose();
            double px = frag.prevX + (frag.posX - frag.prevX) * partial;
            double py = frag.prevY + (frag.posY - frag.prevY) * partial;
            double pz = frag.prevZ + (frag.posZ - frag.prevZ) * partial;
            poses.translate(px, py, pz);
            double yawA = frag.prevYaw + (frag.yaw - frag.prevYaw) * partial;
            double pitchA = frag.prevPitch + (frag.pitch - frag.prevPitch) * partial;
            double rollA = frag.prevRoll + (frag.roll - frag.prevRoll) * partial;
            poses.mulPose(Axis.ZP.rotationDegrees((float) pitchA));
            poses.mulPose(Axis.YP.rotationDegrees((float) yawA));
            poses.mulPose(Axis.XP.rotationDegrees((float) rollA));
            poses.scale(0.75F, 0.75F, 0.75F);
            obj.draw(frag.type.model, poses.last(), buffer, light, overlay, 0xFFFFFFFF);
            poses.popPose();
        }
        poses.popPose();
        super.render(mass, yaw, partial, poses, buffers, light);
    }
}
