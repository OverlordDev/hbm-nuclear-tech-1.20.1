package com.hbm.port.client.tesr;

import com.hbm.port.machine.ammopress.AmmoPressBlock;
import com.hbm.port.machine.ammopress.AmmoPressEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderAmmoPress}: Frame, the Press head dropping by {@code press * 0.25},
 * the Shells tray at {@code lift * 0.5 - 0.5} and the Bullets while retracting/lowering.
 * The port entity carries no {@code lift}/{@code press}/{@code animState} client state (its
 * class notes say the animation was dropped with the renderer), so the original
 * {@code TileEntityMachineAmmoPress} state machine is replayed as a pure function of world
 * time while a recipe is selected: LIFTING 40 t, PRESSING 20 t, RETRACTING 20 t, LOWERING
 * 40 t. The port block has no FACING state (only ALONG_Z), so the facing switch becomes
 * 90 degrees when the long axis runs along Z, 0 otherwise.
 */
final class AmmoPressRenderer extends TesrRenderer<AmmoPressEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/ammo_press.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/ammo_press.png");

    @Override
    public void render(AmmoPressEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        if (tile.getBlockState().getValue(AmmoPressBlock.ALONG_Z)) rotY(pose, 90);

        double lift = 0, press = 0;
        boolean bullets = false;
        if (tile.selectedRecipe >= 0) {
            double t = (time(tile, partial) % 120 + 120) % 120;
            if (t < 40) {
                lift = t / 40;
            } else if (t < 60) {
                lift = 1;
                press = (t - 40) / 20;
            } else if (t < 80) {
                lift = 1;
                press = 1 - (t - 60) / 20;
                bullets = true;
            } else {
                lift = 1 - (t - 80) / 40;
                bullets = true;
            }
        }

        part(MESH, "Frame", pose, buffers, TEX, light, overlay);

        pose.pushPose();
        pose.translate(0, -press * 0.25, 0);
        part(MESH, "Press", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.pushPose();
        pose.translate(0, lift * 0.5 - 0.5, 0);
        part(MESH, "Shells", pose, buffers, TEX, light, overlay);
        if (bullets) part(MESH, "Bullets", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.popPose();
    }
}
