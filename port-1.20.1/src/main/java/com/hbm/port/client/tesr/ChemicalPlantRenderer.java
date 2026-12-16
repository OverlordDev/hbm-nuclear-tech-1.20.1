package com.hbm.port.client.tesr;

import com.hbm.port.machine.chemical.ChemicalPlantEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderChemicalPlant}: Base/Frame/Slider/Spinner with the original
 * {@code prevAnim + (anim - prevAnim) * interp} slide and spinner math, plus the Fluid
 * overlay when {@code didProcess} with the averaged recipe colour, alpha 0.5 and the
 * texture-matrix UV scroll ({@code -anim/100}, {@code sps(anim * 0.1) * 0.1 - 0.25}).
 * The original disabled lighting and depth writes for the fluid; the port draws it
 * full-bright through {@code entityTranslucent} (depth writes stay on).
 */
final class ChemicalPlantRenderer extends Render3BaseRenderer<ChemicalPlantEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/chemical_plant.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/chemical_plant.png");
    private static final ResourceLocation FLUID_TEX = tex("textures/models/machines/chemical_plant_fluid.png");

    @Override
    public void render(ChemicalPlantEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        rotY(pose, 90);
        faceY(pose, horizontalFacing(tile.getBlockState()), 0, 90, 180, 270);

        float anim = (float) lerp(tile.prevAnim, tile.anim, partial);
        part(MESH, "Base", pose, buffers, TEX, light, overlay);
        if (tile.frame) part(MESH, "Frame", pose, buffers, TEX, light, overlay);

        pose.pushPose();
        pose.translate(sps(anim * 0.125D) * 0.375D, 0, 0);
        part(MESH, "Slider", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        rotY(pose, (anim * 15F) % 360F);
        pose.translate(-0.5, 0, -0.5);
        part(MESH, "Spinner", pose, buffers, TEX, light, overlay);
        pose.popPose();

        if (tile.didProcess && tile.renderColors > 0) {
            int color = argb(tile.renderColorR / 255F, tile.renderColorG / 255F,
                    tile.renderColorB / 255F, 0x80);
            float shiftU = -anim / 100F;
            float shiftV = (float) (sps(anim * 0.1D) * 0.1D - 0.25D);
            var out = buffers.getBuffer(RenderType.entityTranslucent(FLUID_TEX));
            MESH.draw("Fluid", pose.last(), out, FULL, overlay, color, shiftU, shiftV);
        }
        pose.popPose();
    }
}
