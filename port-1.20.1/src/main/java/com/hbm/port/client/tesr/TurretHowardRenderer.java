package com.hbm.port.client.tesr;

import com.hbm.port.machine.turret.TurretHowardEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderTurretHoward}: CIWS carriage, body at pivot 2.25, counter-spinning barrels. */
final class TurretHowardRenderer extends TurretRendererBase<TurretHowardEntity> {
    protected static final TesrObjMesh MESH = TesrObjMesh.get("models/turrets/turret_howard.obj");
    protected static final ResourceLocation CARRIAGE_TEX = tex("textures/models/turrets/carriage_ciws.png");
    protected static final ResourceLocation BODY_TEX = tex("textures/models/turrets/howard.png");
    protected static final ResourceLocation BARRELS_TEX = tex("textures/models/turrets/howard_barrels.png");

    @Override
    public void render(TurretHowardEntity turret, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        double[] center = toCenter(pose, turret);
        renderConnectors(turret, pose, buffers, light, overlay, true, null, center);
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
        pose.pushPose();
        pose.translate(0, 2, 0);
        rotX(pose, rot);
        pose.translate(0, -2, 0);
        part(MESH, "BarrelsBottom", pose, buffers, BARRELS_TEX, light, overlay);
        pose.popPose();
        pose.popPose();
    }
}
