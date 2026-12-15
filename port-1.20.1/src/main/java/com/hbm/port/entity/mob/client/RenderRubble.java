package com.hbm.port.entity.mob.client;

import com.hbm.port.entity.mob.EntityRubble;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Port of {@code com.hbm.render.entity.projectile.RenderRubble}.
 *
 * <p>Kept: the {@code ModelRubble} draw with the 180 degree X flip and the tumbling rotation of
 * {@code ((ticksExisted + partial) % 360) * 10} degrees about (1, 1, 1) every tick. Dropped:
 * the per-block texture lookup by stored id/meta ({@code RenderBlocks} icon name) has no
 * 1.20.1 equivalent reachable here, so the stone fallback the original itself uses for a missing
 * icon is drawn always; the stored block and meta stay synced on the entity for callers.</p>
 */
public class RenderRubble extends EntityRenderer<EntityRubble> {
    private static final ResourceLocation STONE_TEX =
            new ResourceLocation("minecraft", "textures/block/stone.png");
    private final RubbleModel model;

    public RenderRubble(EntityRendererProvider.Context context) {
        super(context);
        this.model = new RubbleModel(context.bakeLayer(MobClient.RUBBLE_LAYER));
        this.shadowRadius = 0F;
    }

    @Override
    public ResourceLocation getTextureLocation(EntityRubble rubble) {
        return STONE_TEX;
    }

    @Override
    public void render(EntityRubble rubble, float yaw, float partial, PoseStack poses,
                       MultiBufferSource buffers, int light) {
        poses.pushPose();
        poses.mulPose(Axis.XP.rotationDegrees(180F));
        float angle = ((rubble.tickCount + partial) % 360F) * 10F;
        poses.mulPose(new Quaternionf().rotationAxis((float) Math.toRadians(angle), new Vector3f(1, 1, 1)));
        var buffer = buffers.getBuffer(RenderType.entityCutout(STONE_TEX));
        this.model.renderToBuffer(poses, buffer, light, 0, 1.0F, 1.0F, 1.0F, 1.0F);
        poses.popPose();
        super.render(rubble, yaw, partial, poses, buffers, light);
    }
}
