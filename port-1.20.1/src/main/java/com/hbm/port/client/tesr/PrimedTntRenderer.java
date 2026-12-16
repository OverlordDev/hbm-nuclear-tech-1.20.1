package com.hbm.port.client.tesr;

import com.hbm.port.block.bomb.PrimedExplosiveEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.pipeline.VertexConsumerWrapper;

/**
 * Port of {@code RenderTNTPrimedBase}: draws the primed block's baked model rotated -90
 * around Y, with the original fuse proximity scale (last 10 ticks, fourth-power curve,
 * up to 1.3x) and the every-fifth-tick white alpha flash ({@code fuse / 5 % 2 == 0}) whose
 * alpha is {@code (1 - (fuse - partial + 1) / 100) * 0.8}. In 1.7.10 {@code renderBlockAsItem}
 * used the block's world brightness; the port passes the renderer's packed entity light.
 * The flash pass multiplies the block model's vertex alpha through a translucent bucket
 * (original BLEND SRC_ALPHA/DST_ALPHA, lighting and texture off).
 */
public final class PrimedTntRenderer extends EntityRenderer<PrimedExplosiveEntity> {
    public PrimedTntRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.5F;
    }

    @Override
    public void render(PrimedExplosiveEntity entity, float entityYaw, float partial, PoseStack pose,
            MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90F));

        int fuse = entity.getRenderFuse();
        if ((float) fuse - partial + 1F < 10F) {
            float f2 = 1F - ((float) fuse - partial + 1F) / 10F;
            f2 = Mth.clamp(f2, 0F, 1F);
            f2 *= f2;
            f2 *= f2;
            float scale = 1F + f2 * 0.3F;
            pose.scale(scale, scale, scale);
        }

        float flashAlpha = Mth.clamp((1F - ((float) fuse - partial + 1F) / 100F) * 0.8F, 0F, 1F);
        BlockState state = entity.getBomb().defaultBlockState();
        var dispatcher = Minecraft.getInstance().getBlockRenderer();
        dispatcher.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);

        if (fuse / 5 % 2 == 0) {
            pose.scale(1.01F, 1.01F, 1.01F);
            MultiBufferSource flashBuffers = type -> new AlphaVertexConsumer(
                    buffers.getBuffer(RenderType.translucent()), flashAlpha);
            dispatcher.renderSingleBlock(state, pose, flashBuffers, LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY);
        }
        pose.popPose();
        super.render(entity, entityYaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(PrimedExplosiveEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }

    /** Multiplies every vertex alpha by the flash opacity. */
    private static final class AlphaVertexConsumer extends VertexConsumerWrapper {
        private final float alpha;

        AlphaVertexConsumer(VertexConsumer parent, float alpha) {
            super(parent);
            this.alpha = alpha;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int a) {
            this.parent.color(red, green, blue, Math.round(a * this.alpha));
            return this;
        }
    }
}
