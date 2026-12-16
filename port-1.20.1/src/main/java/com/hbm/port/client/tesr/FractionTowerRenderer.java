package com.hbm.port.client.tesr;

import com.hbm.port.machine.oil.FractionTowerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderFractionTower}: static fraction_tower.obj, no facing rotation. */
final class FractionTowerRenderer extends Render3BaseRenderer<FractionTowerEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/fraction_tower.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/fraction_tower.png");

    @Override
    public void render(FractionTowerEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
