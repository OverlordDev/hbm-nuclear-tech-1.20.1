package com.hbm.port.client.tesr;

import com.hbm.port.machine.turret.TurretFriendlyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderTurretFriendly}: the Chekhov draw with the friendly base/carriage skins. */
final class TurretFriendlyRenderer extends TurretRendererBase<TurretFriendlyEntity> {
    private static final ResourceLocation BASE_TEX = tex("textures/models/turrets/base_friendly.png");
    private static final ResourceLocation CARRIAGE_TEX = tex("textures/models/turrets/carriage_friendly.png");
    private static final ResourceLocation BODY_TEX = tex("textures/models/turrets/chekhov.png");
    private static final ResourceLocation BARRELS_TEX = tex("textures/models/turrets/chekhov_barrels.png");

    @Override
    public void render(TurretFriendlyEntity turret, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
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
