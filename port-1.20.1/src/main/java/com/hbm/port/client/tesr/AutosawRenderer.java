package com.hbm.port.client.tesr;

import com.hbm.port.machine.autosawicf.AutosawEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderAutosaw} including its item-render {@code renderCommon} path: the arm
 * chain (yaw about -Y, engine jitter, upper/lower/tip pivots at 1.75/-4/-8, sawblade spin
 * about -Y at -10) is transcribed transform for transform, driven by the entity's synced
 * {@code rotationYaw/rotationPitch/spin} fields. The inventory variant of the original
 * (fixed pose, wall-clock spin) has no 1.20.1 equivalent wired here; the block item keeps
 * its cube model.
 */
final class AutosawRenderer extends TesrRenderer<AutosawEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/autosaw.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/autosaw.png");

    @Override
    public void render(AutosawEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        double turn = lerp(tile.prevRotationYaw, tile.rotationYaw, partial);
        double angle = 80 - lerp(tile.prevRotationPitch, tile.rotationPitch, partial);
        double spin = lerp(tile.lastSpin, tile.spin, partial);
        double engine = tile.isOn ? Math.sin(time(tile, partial) * 2 % (Math.PI * 2)) : 0;

        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        part(MESH, "Base", pose, buffers, TEX, light, overlay);

        rotY(pose, -turn);
        part(MESH, "Main", pose, buffers, TEX, light, overlay);

        pose.pushPose();
        pose.translate(0, engine * 0.01, 0);
        part(MESH, "Engine", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.translate(0, 1.75, 0);
        rotX(pose, angle);
        pose.translate(0, -1.75, 0);
        part(MESH, "ArmUpper", pose, buffers, TEX, light, overlay);

        pose.translate(0, 1.75, -4);
        rotX(pose, -angle * 2);
        pose.translate(0, -1.75, 4);
        pose.translate(-0.01, 0, 0);
        part(MESH, "ArmLower", pose, buffers, TEX, light, overlay);
        pose.translate(0.01, 0, 0);

        pose.translate(0, 1.75, -8);
        rotX(pose, angle);
        pose.translate(0, -1.75, 8);
        part(MESH, "ArmTip", pose, buffers, TEX, light, overlay);

        pose.translate(0, 1.75, -10);
        rotY(pose, -spin);
        pose.translate(0, -1.75, 10);
        part(MESH, "Sawblade", pose, buffers, TEX, light, overlay);

        pose.popPose();
    }
}
