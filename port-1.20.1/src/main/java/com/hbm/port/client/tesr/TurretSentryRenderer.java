package com.hbm.port.client.tesr;

import com.hbm.port.machine.turret.TurretSentryEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderTurretSentry} (both sentries): base, yaw-only pivot (no -90 offset),
 * body pitched about 1.25 by -pitch, recoiling barrels; the damaged right barrel is tilted a
 * fixed 25 degrees instead of recoiling, exactly like the original.
 */
final class TurretSentryRenderer extends TurretRendererBase<TurretSentryEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/turrets/turret_sentry.obj");
    private static final ResourceLocation TEX = tex("textures/models/turrets/sentry.png");
    private static final ResourceLocation DAMAGED_TEX = tex("textures/models/turrets/sentry_damaged.png");

    @Override
    public void render(TurretSentryEntity turret, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        boolean damaged = turret instanceof com.hbm.port.machine.turret.TurretSentryDamagedEntity;
        ResourceLocation texture = damaged ? DAMAGED_TEX : TEX;
        pose.pushPose();
        toCenter(pose, turret);
        part(MESH, "Base", pose, buffers, texture, light, overlay);
        double yaw = -Math.toDegrees(lerp(turret.lastRotationYaw, turret.rotationYaw, partial));
        double pitch = pitchDeg(turret, partial);
        rotY(pose, yaw);
        part(MESH, "Pivot", pose, buffers, texture, light, overlay);
        pose.translate(0, 1.25, 0);
        rotX(pose, -pitch);
        pose.translate(0, -1.25, 0);
        part(MESH, "Body", pose, buffers, texture, light, overlay);
        part(MESH, "Drum", pose, buffers, texture, light, overlay);
        pose.pushPose();
        pose.translate(0, 0, lerp(turret.lastBarrelLeftPos, turret.barrelLeftPos, partial) * -0.5);
        part(MESH, "BarrelL", pose, buffers, texture, light, overlay);
        pose.popPose();
        pose.pushPose();
        if (damaged) {
            pose.translate(0, 1.5, 0.5);
            rotX(pose, 25);
            pose.translate(0, -1.5, -0.5);
        } else {
            pose.translate(0, 0, lerp(turret.lastBarrelRightPos, turret.barrelRightPos, partial) * -0.5);
        }
        part(MESH, "BarrelR", pose, buffers, texture, light, overlay);
        pose.popPose();
        pose.popPose();
    }
}
