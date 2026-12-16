package com.hbm.port.client.tesr;

import com.hbm.port.block.legacy3.SatLinkEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderSatLink}: Base offset by half a block along facing plus its
 * DOWN-rotated neighbour direction (the 1.20.1 {@code getCounterClockWise}, which has the
 * same rotation table), Rotor yawed by {@code rot}, Dish pitched by {@code lift} about the
 * (0, 7.375) pivot. Driven by the entity's synced rot/lift fields.
 */
final class SatLinkRenderer extends TesrRenderer<SatLinkEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/satlink.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/satlink.png");

    @Override
    public void render(SatLinkEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Direction dir = facing(tile.getBlockState());
        Direction rot = dir.getCounterClockWise();
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        rotY(pose, 180);
        pose.translate((dir.getStepX() + rot.getStepX()) * 0.5, 0, (dir.getStepZ() + rot.getStepZ()) * 0.5);

        part(MESH, "Base", pose, buffers, TEX, light, overlay);
        rotY(pose, lerp(tile.prevRot, tile.rot, partial));
        part(MESH, "Rotor", pose, buffers, TEX, light, overlay);
        pose.translate(0, 7.375, 0);
        rotZ(pose, lerp(tile.prevLift, tile.lift, partial));
        pose.translate(0, -7.375, 0);
        part(MESH, "Dish", pose, buffers, TEX, light, overlay);

        pose.popPose();
    }
}
