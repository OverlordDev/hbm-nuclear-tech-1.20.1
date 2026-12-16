package com.hbm.port.client.tesr;

import com.hbm.port.machine.chemfactory.ChemFactoryEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderChemicalFactory}: Base, Frame (when a block sits three above the core,
 * the original {@code frame} test), and the two fans counter-rotating at {@code -anim * 45}
 * degrees about their +/-1 pivots. The port entity has no client {@code anim} counter (it only
 * advances server-side while a module processes), so {@code anim} is the world time while any
 * module progress is running and 0 otherwise; the fans therefore snap to rest when the machine
 * idles instead of freezing mid-turn. Smooth shading has no 1.20.1 equivalent and is dropped,
 * as in the other port OBJ renderers.
 */
final class ChemFactoryRenderer extends TesrRenderer<ChemFactoryEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/chemical_factory.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/chemical_factory.png");

    @Override
    public void render(ChemFactoryEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        rotY(pose, 90);
        faceY(pose, facing(tile.getBlockState()), 0, 180, 90, 270);

        boolean working = false;
        for (double p : tile.progress) working |= p > 0;
        double anim = working ? time(tile, partial) : 0;

        part(MESH, "Base", pose, buffers, TEX, light, overlay);
        if (blockAbove(tile, 3)) part(MESH, "Frame", pose, buffers, TEX, light, overlay);

        pose.pushPose();
        pose.translate(1, 0, 0);
        rotY(pose, -anim * 45 % 360);
        pose.translate(-1, 0, 0);
        part(MESH, "Fan1", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.pushPose();
        pose.translate(-1, 0, 0);
        rotY(pose, -anim * 45 % 360);
        pose.translate(1, 0, 0);
        part(MESH, "Fan2", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.popPose();
    }
}
