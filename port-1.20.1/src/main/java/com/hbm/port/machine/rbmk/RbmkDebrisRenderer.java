package com.hbm.port.machine.rbmk;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Minimal static-cube renderer for {@link RbmkDebrisEntity}. The original uses a wavefront
 * model with per-type scale; stage 3 renders the matching debris shell block with the same
 * per-type scale and the original 10 degree per tick spin. No TESR, no custom model, no sound.
 */
public class RbmkDebrisRenderer extends EntityRenderer<RbmkDebrisEntity> {

    public RbmkDebrisRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.25F;
    }

    @Override
    public void render(RbmkDebrisEntity entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        BlockState state = RbmkStage3Registration.PRIBRIS.get().defaultBlockState();
        float scale = switch (entity.getDebrisType()) {
            case BLANK, ROD -> 0.5F;
            case FUEL, GRAPHITE -> 0.25F;
            case ELEMENT, LID -> 1F;
        };
        float rot = Mth.lerp(partialTick, entity.getLastRot(), entity.getRot());

        pose.pushPose();
        pose.translate(0D, entity.getBbHeight() * 0.5D, 0D);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(rot));
        pose.scale(scale, scale, scale);
        pose.translate(-0.5D, -0.5D, -0.5D);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, pose, buffer, packedLight,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(RbmkDebrisEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
