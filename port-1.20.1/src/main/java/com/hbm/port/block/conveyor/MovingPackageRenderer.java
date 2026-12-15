package com.hbm.port.block.conveyor;

import com.hbm.port.block.crate.CrateRegistration;
import com.mojang.blaze3d.vertex.PoseStack;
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
 * Port of {@code com.hbm.render.entity.item.RenderMovingPackage}: the package is drawn as a crate
 * ({@code ModBlocks.crate} in the original) scaled by two and lowered by 0.0125, whatever it
 * contains. The crate item is the port's supply crate, whose model and textures are the
 * byte-identical originals from the crate slice; the visual result was not checked in a client.
 */
public class MovingPackageRenderer extends EntityRenderer<EntityMovingPackage> {
    private ItemStack dummy;

    public MovingPackageRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(EntityMovingPackage entity, float yaw, float partialTick, PoseStack pose,
            MultiBufferSource buffer, int light) {
        if (this.dummy == null) {
            this.dummy = new ItemStack(CrateRegistration.CRATE.get().asItem());
        }

        pose.pushPose();
        pose.translate(0.0D, -0.0125D, 0.0D);
        pose.scale(2.0F, 2.0F, 2.0F);
        Minecraft.getInstance().getItemRenderer().renderStatic(this.dummy, ItemDisplayContext.GROUND,
                light, OverlayTexture.NO_OVERLAY, pose, buffer, entity.level(), entity.getId());
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityMovingPackage entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
