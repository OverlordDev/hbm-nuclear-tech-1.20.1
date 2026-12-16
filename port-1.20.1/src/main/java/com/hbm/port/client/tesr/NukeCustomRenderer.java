package com.hbm.port.client.tesr;

import com.hbm.port.block.bomb.nuke.NukeBomb2Entity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderNukeCustom}: the LilBoy draw with the custom-bomb skin (cull off in the original). */
final class NukeCustomRenderer extends NukeRendererBase<NukeBomb2Entity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/lilboy1.obj");
    private static final ResourceLocation TEX = tex("textures/models/customnuke.png");

    @Override
    public void render(NukeBomb2Entity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        begin(pose, tile, 0, 90, 270, 180, 0);
        pose.translate(-2, 0, 0);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
