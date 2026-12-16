package com.hbm.port.client.tesr;

import com.hbm.port.machine.turret.Turret2Ammo;
import com.hbm.port.machine.turret.TurretHimarsEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderTurretHIMARS} including its loaded-pod caps. The crane, tube and caps
 * stay inside the launcher pitch frame exactly like the original (no pop between them).
 * Pod model types/textures are the original {@code ItemAmmoHIMARS.HIMARSRocket} table:
 * standard pods are sixfold (type 0), the two single pods are type 1.
 */
final class TurretHimarsRenderer extends TurretRendererBase<TurretHimarsEntity> {
    private static final TesrObjMesh ARTY = TesrObjMesh.get("models/turrets/turret_arty.obj");
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/turrets/turret_himars.obj");
    private static final ResourceLocation ARTY_TEX = tex("textures/models/turrets/arty.png");
    private static final ResourceLocation TEX = tex("textures/models/turrets/himars.png");
    private static final String[] POD_TEX = {
            "himars_standard", "himars_single", "himars_standard_he", "himars_standard_wp",
            "himars_standard_tb", "himars_single_tb", "himars_standard_mini_nuke", "himars_standard_lava"};

    @Override
    public void render(TurretHimarsEntity turret, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        toCenter(pose, turret);
        part(ARTY, "Base", pose, buffers, ARTY_TEX, light, overlay);
        rotY(pose, yawDeg(turret, partial) - 90);
        part(MESH, "Carriage", pose, buffers, TEX, light, overlay);
        pose.translate(0, 2.25, 2);
        rotX(pose, pitchDeg(turret, partial));
        pose.translate(0, -2.25, -2);
        part(MESH, "Launcher", pose, buffers, TEX, light, overlay);
        double crane = lerp(turret.lastCrane, turret.crane, partial);
        pose.translate(0, 0, crane * -5D);
        part(MESH, "Crane", pose, buffers, TEX, light, overlay);
        if (turret.typeLoaded >= 0) {
            Turret2Ammo.Pod pod = Turret2Ammo.podById(turret.typeLoaded);
            ResourceLocation podTex = tex("textures/models/projectiles/" + POD_TEX[Math.max(0, Math.min(POD_TEX.length - 1, turret.typeLoaded))] + ".png");
            if (pod != null && pod.amount == 1) {
                part(MESH, "TubeSingle", pose, buffers, podTex, light, overlay);
                if (turret.hasAmmo()) part(MESH, "CapSingle", pose, buffers, podTex, light, overlay);
            } else {
                part(MESH, "TubeStandard", pose, buffers, podTex, light, overlay);
                for (int i = 0; i < turret.ammo; i++) {
                    part(MESH, "CapStandard" + (5 - i + 1), pose, buffers, podTex, light, overlay);
                }
            }
        }
        pose.popPose();
    }
}
