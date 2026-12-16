package com.hbm.port.client.tesr;

import com.hbm.port.machine.turret.TurretFritzEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderTurretFritz}: Chekhov base/carriage with the Fritz gun at pivot 1.5.
 * Connectors take the tank fluid type like the original; the port tank is not synced to the
 * client beyond the persistent save, so the fluid check uses the client's local tank type.
 */
final class TurretFritzRenderer extends TurretRendererBase<TurretFritzEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/turrets/turret_fritz.obj");
    private static final ResourceLocation GUN_TEX = tex("textures/models/turrets/fritz.png");

    @Override
    public void render(TurretFritzEntity turret, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        double[] center = toCenter(pose, turret);
        renderConnectors(turret, pose, buffers, light, overlay, true, turret.tank.getTankType(), center);
        part(CHEKHOV, "Base", pose, buffers, BASE_TEX, light, overlay);
        rotY(pose, yawDeg(turret, partial));
        part(CHEKHOV, "Carriage", pose, buffers, CARRIAGE_TEX, light, overlay);
        pose.translate(0, 1.5, 0);
        rotZ(pose, pitchDeg(turret, partial));
        pose.translate(0, -1.5, 0);
        part(MESH, "Gun", pose, buffers, GUN_TEX, light, overlay);
        pose.popPose();
    }
}
