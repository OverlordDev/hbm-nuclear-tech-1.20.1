package com.hbm.port.client.tesr;

import com.hbm.port.machine.turret.TurretChekhovEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderTurretChekhov}: base, carriage, body pitched at 1.5, spinning barrels. */
final class TurretChekhovRenderer extends TurretRendererBase<TurretChekhovEntity> {
    private static final ResourceLocation BODY_TEX = tex("textures/models/turrets/chekhov.png");
    private static final ResourceLocation BARRELS_TEX = tex("textures/models/turrets/chekhov_barrels.png");

    @Override
    public void render(TurretChekhovEntity turret, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        double[] center = toCenter(pose, turret);
        renderConnectors(turret, pose, buffers, light, overlay, true, null, center);
        part(CHEKHOV, "Base", pose, buffers, BASE_TEX, light, overlay);
        rotY(pose, yawDeg(turret, partial));
        part(CHEKHOV, "Carriage", pose, buffers, CARRIAGE_TEX, light, overlay);
        pose.translate(0, 1.5, 0);
        rotZ(pose, pitchDeg(turret, partial));
        pose.translate(0, -1.5, 0);
        part(CHEKHOV, "Body", pose, buffers, BODY_TEX, light, overlay);
        float rot = (float) lerp(turret.lastSpin, turret.spin, partial);
        pose.translate(0, 1.5, 0);
        rotX(pose, -rot);
        pose.translate(0, -1.5, 0);
        part(CHEKHOV, "Barrels", pose, buffers, BARRELS_TEX, light, overlay);
        pose.popPose();
    }
}
