package com.hbm.port.client.tesr;

import com.hbm.port.machine.workshop.RotaryFurnaceEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderRotaryFurnace}: facing table, Furnace, and the Piston shifted on Y by
 * {@code sps(anim * 0.75 * 0.125) * 0.5 - 0.5} with the client-ticked {@code lastAnim -> anim}.
 * The original block renderer never draws the model's Plane group.
 */
final class RotaryFurnaceRenderer extends Render3BaseRenderer<RotaryFurnaceEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/rotary_furnace.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/rotary_furnace.png");

    @Override
    public void render(RotaryFurnaceEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 90, 270, 180, 0);
        part(MESH, "Furnace", pose, buffers, TEX, light, overlay);

        float anim = (float) lerp(tile.lastAnim, tile.anim, partial);
        pose.pushPose();
        pose.translate(0D, sps((anim * 0.75D) * 0.125D) * 0.5D - 0.5D, 0D);
        part(MESH, "Piston", pose, buffers, TEX, light, overlay);
        pose.popPose();
        pose.popPose();
    }
}
