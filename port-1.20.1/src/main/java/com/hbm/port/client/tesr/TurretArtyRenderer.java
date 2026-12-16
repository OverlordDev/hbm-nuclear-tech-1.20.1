package com.hbm.port.client.tesr;

import com.hbm.port.machine.turret.TurretArtyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code RenderTurretArty}: base, yaw-90 carriage, cannon pitched about (0,3,0), recoiling barrel. */
final class TurretArtyRenderer extends TurretRendererBase<TurretArtyEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/turrets/turret_arty.obj");
    private static final ResourceLocation TEX = tex("textures/models/turrets/arty.png");

    @Override
    public void render(TurretArtyEntity turret, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        toCenter(pose, turret);
        part(MESH, "Base", pose, buffers, TEX, light, overlay);
        rotY(pose, yawDeg(turret, partial) - 90);
        part(MESH, "Carriage", pose, buffers, TEX, light, overlay);
        pose.translate(0, 3, 0);
        rotX(pose, pitchDeg(turret, partial));
        pose.translate(0, -3, 0);
        part(MESH, "Cannon", pose, buffers, TEX, light, overlay);
        double barrel = lerp(turret.lastBarrelPos, turret.barrelPos, partial);
        pose.translate(0, 0, barrel * 2.5);
        part(MESH, "Barrel", pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
