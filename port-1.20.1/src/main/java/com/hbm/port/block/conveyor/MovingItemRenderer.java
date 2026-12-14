package com.hbm.port.block.conveyor;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Random;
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
 * Port of {@code com.hbm.render.entity.item.RenderMovingItem}: the item rides the belt at the same
 * random 0..1/16 height offset (seeded by the entity id). The original rotated non-block items 90
 * degrees around X and lowered them by 3/16; 1.20.1's {@code GROUND} display context already
 * contains that transform for flat items, so only the height offset is applied here.
 */
public class MovingItemRenderer extends EntityRenderer<EntityMovingItem> {
    public MovingItemRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(EntityMovingItem entity, float yaw, float partialTick, PoseStack pose,
            MultiBufferSource buffer, int light) {
        ItemStack stack = entity.getItemStack();
        if (stack.isEmpty()) return;

        Random random = new Random(entity.getId());
        pose.pushPose();
        pose.translate(0.0D, random.nextDouble() * 0.0625D, 0.0D);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.GROUND,
                light, OverlayTexture.NO_OVERLAY, pose, buffer, entity.level(), entity.getId());
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityMovingItem entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
