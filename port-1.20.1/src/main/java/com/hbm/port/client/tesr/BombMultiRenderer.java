package com.hbm.port.client.tesr;

import com.hbm.port.block.bomb.multi.BombMultiEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderBombMulti}: the generic bomb model flipped 180 about X, then yawed by facing. */
final class BombMultiRenderer extends TesrRenderer<BombMultiEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/BombGeneric.obj");
    private static final ResourceLocation TEX = tex("textures/models/BombGeneric.png");

    @Override
    public void render(BombMultiEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        rotX(pose, 180);
        faceY(pose, facing(tile.getBlockState()), 0, 180, 270, 90);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
