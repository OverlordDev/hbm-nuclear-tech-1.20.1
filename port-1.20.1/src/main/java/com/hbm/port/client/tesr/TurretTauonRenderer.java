package com.hbm.port.client.tesr;

import com.hbm.port.machine.turret.TurretTauonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderTurretTauon}: Chekhov base/carriage, Tauon cannon at pivot 1.5, the
 * orange RANDOM LINE beam while {@code beam > 0}, then the spinning rotor at pivot 1.375.
 */
final class TurretTauonRenderer extends TurretRendererBase<TurretTauonEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/turrets/turret_tauon.obj");
    private static final ResourceLocation TEX = tex("textures/models/turrets/tauon.png");

    @Override
    public void render(TurretTauonEntity turret, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        double[] center = toCenter(pose, turret);
        renderConnectors(turret, pose, buffers, light, overlay, true, null, center);
        part(CHEKHOV, "Base", pose, buffers, BASE_TEX, light, overlay);
        rotY(pose, yawDeg(turret, partial));
        part(CHEKHOV, "Carriage", pose, buffers, CARRIAGE_TEX, light, overlay);
        pose.translate(0, 1.5, 0);
        rotZ(pose, pitchDeg(turret, partial));
        pose.translate(0, -1.5, 0);
        part(MESH, "Cannon", pose, buffers, TEX, light, overlay);
        if (turret.beam > 0) {
            pose.pushPose();
            pose.translate(0, 1.5, 0);
            int start = (int) (time(turret, partial) / 5 % 360);
            TesrBeam.pront(pose, buffers, turret.lastDist, 0, 0, TesrBeam.Wave.RANDOM, TesrBeam.Beam.LINE,
                    0xffa200, 0xffd000, start, (int) turret.lastDist + 1, 0.1F, 0, 0);
            pose.popPose();
        }
        float rot = (float) lerp(turret.lastSpin, turret.spin, partial);
        pose.translate(0, 1.375, 0);
        rotX(pose, -rot);
        pose.translate(0, -1.375, 0);
        part(MESH, "Rotor", pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
