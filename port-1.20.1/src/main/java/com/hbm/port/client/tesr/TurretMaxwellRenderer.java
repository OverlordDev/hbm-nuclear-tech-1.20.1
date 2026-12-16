package com.hbm.port.client.tesr;

import com.hbm.port.machine.turret.TurretMaxwellEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderTurretMaxwell}: Howard CIWS carriage, Microwave dish at pivot 1.5 and,
 * while {@code beam > 0}, eight blue spiral SOLID beams from the barrel tip for
 * {@code lastDist - barrelLength} (the original's commented-out quad fan stays commented out).
 */
final class TurretMaxwellRenderer extends TurretRendererBase<TurretMaxwellEntity> {
    private static final TesrObjMesh HOWARD = TesrObjMesh.get("models/turrets/turret_howard.obj");
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/turrets/turret_microwave.obj");
    private static final ResourceLocation CARRIAGE_TEX = tex("textures/models/turrets/carriage_ciws.png");
    private static final ResourceLocation TEX = tex("textures/models/turrets/maxwell.png");

    @Override
    public void render(TurretMaxwellEntity turret, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        double[] center = toCenter(pose, turret);
        renderConnectors(turret, pose, buffers, light, overlay, true, null, center);
        part(CHEKHOV, "Base", pose, buffers, BASE_TEX, light, overlay);
        rotY(pose, yawDeg(turret, partial));
        part(HOWARD, "Carriage", pose, buffers, CARRIAGE_TEX, light, overlay);
        pose.translate(0, 1.5, 0);
        rotZ(pose, pitchDeg(turret, partial));
        pose.translate(0, -1.5, 0);
        part(MESH, "Microwave", pose, buffers, TEX, light, overlay);
        if (turret.beam > 0) {
            double length = turret.lastDist - turret.getBarrelLength();
            pose.pushPose();
            pose.translate(turret.getBarrelLength(), 2, 0);
            for (int i = 0; i < 8; i++) {
                int start = (int) ((time(turret, partial) * -50 + i * 45) % 360);
                TesrBeam.pront(pose, buffers, length, 0, 0, TesrBeam.Wave.SPIRAL, TesrBeam.Beam.SOLID,
                        0x2020ff, 0x2020ff, start, (int) (turret.lastDist + 1), 0.375F, 2, 0.05F);
            }
            pose.popPose();
        }
        pose.popPose();
    }
}
