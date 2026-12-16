package com.hbm.port.client.tesr;

import com.hbm.port.block.bomb.nuke.NukeBombEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderNukeGadget}: Body always, Wires only in fancy graphics like the original. */
final class NukeGadgetRenderer extends NukeRendererBase<NukeBombEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/bombs/gadget.obj");
    private static final ResourceLocation TEX = tex("textures/models/bombs/gadget.png");

    @Override
    public void render(NukeBombEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        begin(pose, tile, 0, 0, 180, 90, 270);
        part(MESH, "Body", pose, buffers, TEX, light, overlay);
        if (Minecraft.getInstance().options.graphicsMode().get() != GraphicsStatus.FAST) {
            part(MESH, "Wires", pose, buffers, TEX, light, overlay);
        }
        pose.popPose();
    }
}
