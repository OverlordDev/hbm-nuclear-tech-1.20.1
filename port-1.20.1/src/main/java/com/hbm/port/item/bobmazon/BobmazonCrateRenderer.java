package com.hbm.port.item.bobmazon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Minimal renderer for {@link BobmazonCrateEntity}.
 *
 * <p>The original used {@code RenderMinerRocket} with the Techne model and the 100 x 100
 * {@code textures/models/bobmazon.png}. The port has no Techne loader, so the crate is drawn as the
 * original catalog item icon, scaled to the 1 x 3 entity. The entity and its payload behavior are
 * unaffected; only the visual is reduced.</p>
 */
public class BobmazonCrateRenderer extends EntityRenderer<BobmazonCrateEntity> {
    public BobmazonCrateRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0F;
    }

    @Override
    public void render(BobmazonCrateEntity entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        ItemStack stack = new ItemStack(BobmazonRegistration.CATALOG.get());
        pose.pushPose();
        pose.translate(0D, 1.5D, 0D);
        pose.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        pose.scale(3F, 3F, 3F);
        pose.translate(-0.5D, -0.5D, -0.5D);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.GROUND,
                packedLight, OverlayTexture.NO_OVERLAY, pose, buffer, entity.level(), entity.getId());
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(BobmazonCrateEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
