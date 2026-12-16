package com.hbm.port.client.tesr;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of {@code RenderGeiger}: geiger_counter.obj with geiger.png and the raw-metadata
 * facing table (N 0, S 180, W 90, E 270), which matches the port's horizontal {@code FACING}
 * property because {@code UtilityBlock} places the geiger in the player's facing direction
 * while the original counted yaw the same way.
 */
final class GeigerRenderer extends Render3BaseRenderer<BlockEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/blocks/geiger_counter.obj");
    private static final ResourceLocation TEX = tex("textures/blocks/geiger.png");

    @Override
    public void render(BlockEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 0, 180, 90, 270);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
