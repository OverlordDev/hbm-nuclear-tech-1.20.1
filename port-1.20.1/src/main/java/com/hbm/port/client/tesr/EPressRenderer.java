package com.hbm.port.client.tesr;

import com.hbm.port.machine.epresschamber.EPressEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code RenderEPress}: body at the base, head raised by
 * {@code clamp(1 - press/maxPress) * 0.875} one block up, and the input item held in the
 * frame. The port block has no FACING state, so the NORTH row of the original switch is
 * used on top of its fixed 180 degree base rotation. The held item uses the 1.20.1 item
 * renderer in FIXED context instead of the original {@code RenderItem.renderInFrame}, and
 * takes no reference-capsule glow (the original's third pass only drew the item).
 */
final class EPressRenderer extends TesrRenderer<EPressEntity> {
    private static final TesrObjMesh BODY = TesrObjMesh.get("models/epress_body.obj");
    private static final TesrObjMesh HEAD = TesrObjMesh.get("models/epress_head.obj");
    private static final ResourceLocation TEX_BODY = tex("textures/models/epress_body.png");
    private static final ResourceLocation TEX_HEAD = tex("textures/models/epress_head.png");

    private void base(PoseStack pose) {
        rotY(pose, 180);
        rotY(pose, 270);
    }

    @Override
    public void render(EPressEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        base(pose);
        all(BODY, pose, buffers, TEX_BODY, light, overlay);
        pose.popPose();

        double p = lerp(tile.lastPress, tile.renderPress, partial) / EPressEntity.MAX_PRESS;
        pose.pushPose();
        pose.translate(0.5, 1, 0.5);
        base(pose);
        pose.translate(0, Mth.clamp(1 - p, 0, 1) * 0.875, 0);
        all(HEAD, pose, buffers, TEX_HEAD, light, overlay);
        pose.popPose();

        ItemStack stack = tile.getItem(EPressEntity.SLOT_INPUT);
        if (!stack.isEmpty()) {
            pose.pushPose();
            pose.translate(0.5, 1, 0.5);
            base(pose);
            rotY(pose, 90);
            rotX(pose, -90);
            pose.translate(1.0, 1.0 - 0.0625 * 165 / 100, 0);
            pose.translate(-1, -1.15, 0);
            ItemStack one = stack.copy();
            one.setCount(1);
            Minecraft.getInstance().getItemRenderer().renderStatic(one, ItemDisplayContext.FIXED, light,
                    OverlayTexture.NO_OVERLAY, pose, buffers, tile.getLevel(), tile.getBlockPos().hashCode());
            pose.popPose();
        }
    }
}
