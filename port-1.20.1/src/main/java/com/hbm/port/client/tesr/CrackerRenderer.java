package com.hbm.port.client.tesr;

import com.hbm.port.machine.oil.CrackerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderCatalyticCracker}: static catalytic_cracker.obj with the facing table. */
final class CrackerRenderer extends Render3BaseRenderer<CrackerEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/catalytic_cracker.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/catalytic_cracker.png");

    @Override
    public void render(CrackerEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 90, 270, 180, 0);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
