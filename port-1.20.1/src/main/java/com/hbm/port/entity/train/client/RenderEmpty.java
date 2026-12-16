package com.hbm.port.entity.train.client;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/** Port of the original {@code RenderEmpty} used for the seat and bounding-box dummies. */
public class RenderEmpty extends EntityRenderer<Entity> {
    private static final ResourceLocation EMPTY = new ResourceLocation("minecraft", "textures/misc/empty.png");

    public RenderEmpty(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(Entity entity) {
        return EMPTY;
    }

    @Override
    public void render(Entity entity, float yaw, float partial, PoseStack poses,
            MultiBufferSource buffers, int light) { }
}
