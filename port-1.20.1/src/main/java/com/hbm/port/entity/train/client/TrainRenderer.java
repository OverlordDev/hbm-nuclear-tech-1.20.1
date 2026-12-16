package com.hbm.port.entity.train.client;

import com.hbm.port.block.rails.RailMesh;
import com.hbm.port.entity.train.EntityRailCarBase;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Shared port of {@code RenderTrainCargoTram}/{@code RenderTrainCargoTramTrailer}:
 * the interpolated render offset (core midpoint between the bogies), the yaw/pitch
 * interpolation with the original -720 degree yaw term, and the no-cull OBJ draw.
 */
public abstract class TrainRenderer<T extends EntityRailCarBase> extends EntityRenderer<T> {
    protected TrainRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    protected abstract String meshFile();
    protected abstract ResourceLocation texture();

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture();
    }

    @Override
    public void render(T entity, float yaw, float partial, PoseStack poses,
            MultiBufferSource buffers, int light) {
        poses.pushPose();
        double ix = Mth.lerp(partial, entity.xo, entity.getX());
        double iy = Mth.lerp(partial, entity.yo, entity.getY());
        double iz = Mth.lerp(partial, entity.zo, entity.getZ());
        double rx = entity.renderX == 0.0D && entity.renderY == 0.0D && entity.renderZ == 0.0D
                ? ix : Mth.lerp(partial, entity.lastRenderX, entity.renderX);
        double ry = entity.renderX == 0.0D && entity.renderY == 0.0D && entity.renderZ == 0.0D
                ? iy : Mth.lerp(partial, entity.lastRenderY, entity.renderY);
        double rz = entity.renderX == 0.0D && entity.renderY == 0.0D && entity.renderZ == 0.0D
                ? iz : Mth.lerp(partial, entity.lastRenderZ, entity.renderZ);
        poses.translate(rx - ix, ry - iy, rz - iz);
        float yawInterp = Mth.lerp(partial, entity.yRotO, entity.getYRot()) - 720.0F;
        poses.mulPose(Axis.YP.rotationDegrees(-yawInterp));
        float pitchInterp = Mth.lerp(partial, entity.xRotO, entity.getXRot());
        poses.mulPose(Axis.XP.rotationDegrees(-pitchInterp));
        var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture()));
        RailMesh.get(meshFile()).draw(null, poses.last(), buffer, light, 0);
        afterDraw(entity, poses, buffers, light);
        poses.popPose();
        super.render(entity, yaw, partial, poses, buffers, light);
    }

    protected void afterDraw(T entity, PoseStack poses, MultiBufferSource buffers, int light) { }
}
