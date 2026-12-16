package com.hbm.port.client.tesr;

import com.hbm.port.machine.electrolyser.ElectrolyserEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderElectrolyser}: facing switch then the unconditional 180 turn. */
final class ElectrolyserRenderer extends Render3BaseRenderer<ElectrolyserEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/electrolyser.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/electrolyser.png");

    @Override
    public void render(ElectrolyserEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 0, 180, 90, 270);
        rotY(pose, 180);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
