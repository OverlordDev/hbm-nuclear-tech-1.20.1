package com.hbm.port.client.tesr;

import com.hbm.port.block.bomb.nuke.NukeFallingBomb;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderFallingNuke}: LilBoy1.obj with CustomNuke.png, the original facing
 * switch (data value 2=NORTH 90, 3=SOUTH 270, 4=WEST 180, 5=EAST 0, each followed by the
 * -2 block X shift) and the pitch rotZ ({@code prev + (pitch - prev) * partial}; values
 * below -80 degrees reset to 0). The facing value is now synced through entity data
 * (original data watcher 20) and the pitch follows the original 2-degrees-per-tick drop.
 */
public final class FallingNukeRenderer extends EntityRenderer<NukeFallingBomb> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/LilBoy1.obj");
    private static final ResourceLocation TEX = ResourceLocation.fromNamespaceAndPath("hbm", "textures/models/CustomNuke.png");

    public FallingNukeRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0F;
    }

    @Override
    public void render(NukeFallingBomb entity, float entityYaw, float partial, PoseStack pose,
            MultiBufferSource buffers, int light) {
        pose.pushPose();
        switch (entity.getFacing()) {
            case 2 -> {
                pose.mulPose(Axis.YP.rotationDegrees(90F));
                pose.translate(-2D, 0D, 0D);
            }
            case 4 -> {
                pose.mulPose(Axis.YP.rotationDegrees(180F));
                pose.translate(-2D, 0D, 0D);
            }
            case 3 -> {
                pose.mulPose(Axis.YP.rotationDegrees(270F));
                pose.translate(-2D, 0D, 0D);
            }
            case 5 -> pose.translate(-2D, 0D, 0D);
            default -> { }
        }
        float pitch = entity.xRotO + (entity.getXRot() - entity.xRotO) * partial;
        if (pitch < -80F) pitch = 0F;
        pose.mulPose(Axis.ZP.rotationDegrees(pitch));
        var out = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX));
        MESH.drawAll(pose.last(), out, light, OverlayTexture.NO_OVERLAY, -1);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(NukeFallingBomb entity) {
        return TEX;
    }
}
