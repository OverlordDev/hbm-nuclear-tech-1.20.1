package com.hbm.port.client.tesr;

import com.hbm.port.block.bomb.nuke.NukeBomb2Entity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderNukePrototype}: the Prototype model on the Mike facing table. */
final class NukePrototypeRenderer extends NukeRendererBase<NukeBomb2Entity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/bombs/prototype.obj");
    private static final ResourceLocation TEX = tex("textures/models/bombs/prototype.png");

    @Override
    public void render(NukeBomb2Entity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        begin(pose, tile, 0, 180, 0, 270, 90);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
