package com.hbm.port.client.tesr;

import com.hbm.port.machine.orbusprecass.PrecAssEntity;
import com.hbm.port.machine.orbusprecass.PrecAssRecipe;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code RenderPrecAss}: rotY 90 then the dummyable facing table, Base/Frame, the
 * spinning ring with four arms (arm angles lerped, strikers lerped per arm), and the recipe
 * icon floating at 1.0625 within 35 blocks. The dummy {@code EntityItem} float of the original
 * is replaced by a static FIXED item render.
 */
final class PrecAssRenderer extends TesrRenderer<PrecAssEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/assembly_machine.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/precass.png");

    @Override
    public void render(PrecAssEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        rotY(pose, 90);
        faceY(pose, facing(tile.getBlockState()), 0, 180, 90, 270);
        part(MESH, "Base", pose, buffers, TEX, light, overlay);
        if (tile.frame) part(MESH, "Frame", pose, buffers, TEX, light, overlay);
        pose.pushPose();
        double spin = lerp(tile.prevRing, tile.ring, partial);
        double[] arm = {
                lerp(tile.prevArmAngles[0], tile.armAngles[0], partial),
                lerp(tile.prevArmAngles[1], tile.armAngles[1], partial),
                lerp(tile.prevArmAngles[2], tile.armAngles[2], partial)};
        rotY(pose, spin);
        part(MESH, "Ring", pose, buffers, TEX, light, overlay);
        part(MESH, "Ring2", pose, buffers, TEX, light, overlay);
        for (int i = 0; i < 4; i++) {
            renderArm(arm, lerp(tile.prevStrikers[i], tile.strikers[i], partial), pose, buffers, light, overlay);
            rotY(pose, -90);
        }
        pose.popPose();
        PrecAssRecipe recipe = tile.getRecipe();
        var player = Minecraft.getInstance().player;
        if (recipe != null && player != null
                && player.distanceToSqr(tile.getBlockPos().getX() + 0.5, tile.getBlockPos().getY() + 1, tile.getBlockPos().getZ() + 0.5) < 35 * 35) {
            ItemStack icon = recipe.icon();
            icon.setCount(1);
            pose.pushPose();
            rotY(pose, 90);
            pose.translate(0, 1.0625, 0);
            if (icon.getItem() instanceof BlockItem) {
                pose.translate(0, -0.0625, 0);
            } else {
                rotX(pose, -90);
                pose.translate(0, -0.25, 0);
            }
            pose.scale(1.25F, 1.25F, 1.25F);
            Minecraft.getInstance().getItemRenderer().renderStatic(icon, ItemDisplayContext.FIXED, light, overlay, pose, buffers, tile.getLevel(), 0);
            pose.popPose();
        }
        pose.popPose();
    }

    /** Original {@code RenderPrecAss.renderArm}: three pivoted arm segments plus the spike. */
    static void renderArm(double[] arm, double striker, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0, 1.625, 0.9375);
        rotX(pose, arm[0]);
        pose.translate(0, -1.625, -0.9375);
        part(MESH, "ArmLower1", pose, buffers, TEX, light, overlay);
        pose.translate(0, 2.375, 0.9375);
        rotX(pose, arm[1]);
        pose.translate(0, -2.375, -0.9375);
        part(MESH, "ArmUpper1", pose, buffers, TEX, light, overlay);
        pose.translate(0, 2.375, 0.4375);
        rotX(pose, arm[2]);
        pose.translate(0, -2.375, -0.4375);
        part(MESH, "Head1", pose, buffers, TEX, light, overlay);
        pose.translate(0, striker, 0);
        part(MESH, "Spike1", pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
