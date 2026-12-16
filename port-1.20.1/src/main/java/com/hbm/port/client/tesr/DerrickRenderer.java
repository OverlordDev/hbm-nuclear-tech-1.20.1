package com.hbm.port.client.tesr;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of {@code RenderDerrick} ({@code machine_well}): extra 90 Y turn, the dummyable
 * facing table and derrick.obj with derrick.png.
 */
final class DerrickRenderer extends Render3BaseRenderer<BlockEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/derrick.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/derrick.png");

    @Override
    public void render(BlockEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 90, 270, 180, 0);
        rotY(pose, 90);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
