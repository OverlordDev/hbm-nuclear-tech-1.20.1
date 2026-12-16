package com.hbm.port.client.tesr;

import com.hbm.port.machine.oil.RefineryEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderRefinery}: unconditional 180 turn, refinery.obj or
 * refinery_exploded.obj depending on the synced {@code hasExploded} flag. The original
 * {@code tilted} branch (the {@code TileEntityLoadedBase} foundation wobble) has no port
 * entity counterpart and is omitted.
 */
final class RefineryRenderer extends Render3BaseRenderer<RefineryEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/refinery.obj");
    private static final TesrObjMesh EXPLODED = TesrObjMesh.get("models/refinery_exploded.obj");
    private static final ResourceLocation TEX = tex("textures/models/refinery.png");

    @Override
    public void render(RefineryEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        rotY(pose, 180);
        all(tile.hasExploded ? EXPLODED : MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
