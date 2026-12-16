package com.hbm.port.client.tesr;

import com.hbm.port.machine.turret.TurretRichardEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderTurretRichard}: launcher at pivot 1.5 plus the loaded-missile grid. */
final class TurretRichardRenderer extends TurretRendererBase<TurretRichardEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/turrets/turret_richard.obj");
    private static final ResourceLocation TEX = tex("textures/models/turrets/richard.png");

    @Override
    public void render(TurretRichardEntity turret, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        double[] center = toCenter(pose, turret);
        renderConnectors(turret, pose, buffers, light, overlay, true, null, center);
        part(CHEKHOV, "Base", pose, buffers, BASE_TEX, light, overlay);
        rotY(pose, yawDeg(turret, partial));
        part(CHEKHOV, "Carriage", pose, buffers, CARRIAGE_TEX, light, overlay);
        pose.translate(0, 1.5, 0);
        rotZ(pose, pitchDeg(turret, partial));
        pose.translate(0, -1.5, 0);
        part(MESH, "Launcher", pose, buffers, TEX, light, overlay);
        pose.translate(0, 0.375, 0.1875);
        for (int i = 0; i < turret.loaded; i++) {
            part(MESH, "MissileLoaded", pose, buffers, TEX, light, overlay);
            if (i == 2 || i == 6 || i == 9 || i == 13) pose.translate(0, -0.1875, 0.1875 * 2 + 0.09375);
            else pose.translate(0, 0, -0.1875);
        }
        pose.popPose();
    }
}
