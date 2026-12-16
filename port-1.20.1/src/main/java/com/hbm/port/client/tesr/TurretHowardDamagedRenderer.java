package com.hbm.port.client.tesr;

import com.hbm.port.machine.turret.TurretHowardDamagedEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderTurretHowardDamaged}: the rusted Howard draw. Like the original, the
 * bottom barrels are drawn without their spin pivot (the original has no push/pop there).
 */
final class TurretHowardDamagedRenderer extends TurretRendererBase<TurretHowardDamagedEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/turrets/turret_howard_damaged.obj");
    private static final ResourceLocation BASE_TEX = tex("textures/models/turrets/rusted/base.png");
    private static final ResourceLocation CARRIAGE_TEX = tex("textures/models/turrets/rusted/carriage_ciws.png");
    private static final ResourceLocation BODY_TEX = tex("textures/models/turrets/rusted/howard.png");
    private static final ResourceLocation BARRELS_TEX = tex("textures/models/turrets/rusted/howard_barrels.png");

    @Override
    public void render(TurretHowardDamagedEntity turret, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        double[] center = toCenter(pose, turret);
        part(CHEKHOV, "Base", pose, buffers, BASE_TEX, light, overlay);
        rotY(pose, yawDeg(turret, partial));
        part(MESH, "Carriage", pose, buffers, CARRIAGE_TEX, light, overlay);
        pose.translate(0, 2.25, 0);
        rotZ(pose, pitchDeg(turret, partial));
        pose.translate(0, -2.25, 0);
        part(MESH, "Body", pose, buffers, BODY_TEX, light, overlay);
        float rot = (float) lerp(turret.lastSpin, turret.spin, partial);
        pose.pushPose();
        pose.translate(0, 2.5, 0);
        rotX(pose, -rot);
        pose.translate(0, -2.5, 0);
        part(MESH, "BarrelsTop", pose, buffers, BARRELS_TEX, light, overlay);
        pose.popPose();
        part(MESH, "BarrelsBottom", pose, buffers, BARRELS_TEX, light, overlay);
        pose.popPose();
    }
}
