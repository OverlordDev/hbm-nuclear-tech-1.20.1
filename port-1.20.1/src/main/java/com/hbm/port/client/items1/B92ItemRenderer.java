package com.hbm.port.client.items1;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code ItemRenderGunAnim} (the B92's box-model renderer): the original
 * first-person and equipped/ground transform chains verbatim. The charge-animation
 * rotation/translation ({@code GunB92.getRotationFromAnim} / {@code getTransFromAnim}) is
 * dropped because the ported B92 exposes no equivalent float pair; inventory rendering
 * falls back to the sprite, exactly like the original.
 */
public final class B92ItemRenderer extends ItemObjRenderer {
    private ModelPart root;

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        switch (context) {
            case FIRST_PERSON_RIGHT_HAND, FIRST_PERSON_LEFT_HAND -> {
                pose.mulPose(Axis.ZP.rotationDegrees(-135F));
                pose.translate(-0.5D, 0D, -0.2D);
                pose.scale(0.5F, 0.5F, 0.5F);
                pose.scale(0.5F, 0.5F, 0.5F);
                pose.translate(-0.2D, -0.1D, -0.1D);
            }
            case THIRD_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND, GROUND, FIXED -> {
                pose.mulPose(Axis.ZP.rotationDegrees(-200F));
                pose.mulPose(Axis.YP.rotationDegrees(75F));
                pose.mulPose(Axis.XP.rotationDegrees(-30F));
                pose.translate(0D, -0.2D, -0.5D);
                pose.mulPose(Axis.ZP.rotationDegrees(-5F));
                pose.scale(0.5F, 0.5F, 0.5F);
                pose.translate(-0.3D, -0.4D, 0.15D);
            }
            case GUI -> {
                drawSprite(pose, buffers, tex("textures/item/gun_b92.png"), light, overlay);
                pose.popPose();
                return;
            }
            default -> { }
        }
        if (this.root == null) this.root = B92Model.bake();
        this.root.render(pose, buffer(buffers, tex("textures/models/modelb92sm.png")), light, overlay);
        pose.popPose();
    }
}
