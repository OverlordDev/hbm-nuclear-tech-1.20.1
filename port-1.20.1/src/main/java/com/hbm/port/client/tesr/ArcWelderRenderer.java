package com.hbm.port.client.tesr;

import com.hbm.port.machine.welder.ArcWelderEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code RenderArcWelder}: static arc_welder.obj plus the recipe output item shown
 * in frame on the machine (original {@code display} packet field). The frame draw uses the
 * {@code FIXED} item context through the vanilla item renderer.
 */
final class ArcWelderRenderer extends Render3BaseRenderer<ArcWelderEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/arc_welder.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/arc_welder.png");

    @Override
    public void render(ArcWelderEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 90, 270, 180, 0);
        pose.translate(-0.5, 0, 0);
        all(MESH, pose, buffers, TEX, light, overlay);

        if (!tile.renderDisplay.isEmpty()) {
            ItemStack stack = tile.renderDisplay.copyWithCount(1);
            pose.pushPose();
            pose.translate(0.0625D * 2.5D, 1.125D, 0D);
            rotY(pose, 90);
            rotX(pose, -90);
            pose.scale(1.5F, 1.5F, 1.5F);
            Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED,
                    light, OverlayTexture.NO_OVERLAY, pose, buffers, tile.getLevel(),
                    tile.getBlockPos().hashCode());
            pose.popPose();
        }
        pose.popPose();
    }
}
