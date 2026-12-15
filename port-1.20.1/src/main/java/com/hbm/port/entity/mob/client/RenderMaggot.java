package com.hbm.port.entity.mob.client;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.mob.EntityParasiteMaggot;
import net.minecraft.client.model.SilverfishModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/**
 * Port of {@code com.hbm.render.entity.mob.RenderMaggot}: the silverfish model with the
 * {@code parasite_maggot.png} skin and shadow size 0.3. The original 180 degree death
 * rotation has no 1.20.1 renderer hook and is dropped.
 */
public class RenderMaggot extends LivingEntityRenderer<EntityParasiteMaggot, SilverfishModel<EntityParasiteMaggot>> {
    private static final ResourceLocation TEX =
            new ResourceLocation(HbmPort.MOD_ID, "textures/entity/parasite_maggot.png");

    public RenderMaggot(EntityRendererProvider.Context context) {
        super(context, new SilverfishModel<>(context.bakeLayer(ModelLayers.SILVERFISH)), 0.3F);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityParasiteMaggot maggot) {
        return TEX;
    }
}
