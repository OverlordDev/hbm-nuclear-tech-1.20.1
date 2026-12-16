package com.hbm.port.client.tesr;

import com.hbm.port.machine.converters.MachineDrainEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderDrain}: the static drain model with its facing switch. */
final class DrainRenderer extends TesrRenderer<MachineDrainEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/drain.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/drain.png");

    @Override
    public void render(MachineDrainEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        faceY(pose, facing(tile.getBlockState()), 90, 270, 180, 0);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
