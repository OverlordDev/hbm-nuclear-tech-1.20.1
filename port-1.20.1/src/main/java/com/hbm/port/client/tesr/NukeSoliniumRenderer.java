package com.hbm.port.client.tesr;

import com.hbm.port.block.bomb.nuke.NukeBomb2Entity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderNukeSolinium}: unconditional rotY 90 before the Boy facing table. */
final class NukeSoliniumRenderer extends NukeRendererBase<NukeBomb2Entity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/bombs/ufp.obj");
    private static final ResourceLocation TEX = tex("textures/models/bombs/ufp.png");

    @Override
    public void render(NukeBomb2Entity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        begin(pose, tile, 90, 90, 270, 180, 0);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
