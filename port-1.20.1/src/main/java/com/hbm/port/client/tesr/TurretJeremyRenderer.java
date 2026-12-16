package com.hbm.port.client.tesr;

import com.hbm.port.machine.turret.TurretJeremyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderTurretJeremy}: Chekhov base/carriage with the Jeremy gun at pivot 1.5. */
final class TurretJeremyRenderer extends TurretRendererBase<TurretJeremyEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/turrets/turret_jeremy.obj");
    private static final ResourceLocation GUN_TEX = tex("textures/models/turrets/jeremy.png");

    @Override
    public void render(TurretJeremyEntity turret, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        double[] center = toCenter(pose, turret);
        renderConnectors(turret, pose, buffers, light, overlay, true, null, center);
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
