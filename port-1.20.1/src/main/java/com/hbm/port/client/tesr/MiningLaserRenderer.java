package com.hbm.port.client.tesr;

import com.hbm.port.machine.mininglaser.MiningLaserEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

/**
 * Port of {@code RenderLaserMiner}: Base, the yaw-rotated Pivot and the pitch-rotated Laser
 * head aimed at the interpolated target with the original 1.5-block muzzle inset and
 * atan2 yaw/pitch math, plus the three red SPIRAL SOLID beams while firing. The port's
 * {@code isOn} stands in for the original {@code beam} flag.
 */
final class MiningLaserRenderer extends TesrRenderer<MiningLaserEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/mining_laser.obj");
    private static final ResourceLocation TEX_BASE = tex("textures/models/machines/mining_laser_base.png");
    private static final ResourceLocation TEX_PIVOT = tex("textures/models/machines/mining_laser_pivot.png");
    private static final ResourceLocation TEX_LASER = tex("textures/models/machines/mining_laser_laser.png");

    @Override
    public void render(MiningLaserEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var pos = tile.getBlockPos();
        double tx = (tile.targetX - tile.lastTargetX) * partial + tile.lastTargetX;
        double ty = (tile.targetY - tile.lastTargetY) * partial + tile.lastTargetY;
        double tz = (tile.targetZ - tile.lastTargetZ) * partial + tile.lastTargetZ;
        double vx = tx - pos.getX(), vy = ty - pos.getY() + 3, vz = tz - pos.getZ();

        Vector3f nVec = new Vector3f((float) vx, (float) vy, (float) vz).normalize().mul(1.5F);
        Vector3f vec = new Vector3f((float) (vx - nVec.x), (float) (vy - nVec.y), (float) (vz - nVec.z));

        double yaw = Math.toDegrees(Math.atan2(vec.x, vec.z));
        double sqrt = Math.sqrt(vec.x * vec.x + vec.z * vec.z);
        double pitch = Math.toDegrees(Math.atan2(vec.y, sqrt));

        pose.pushPose();
        pose.translate(0.5, -1, 0.5);

        part(MESH, "Base", pose, buffers, TEX_BASE, light, overlay);

        pose.pushPose();
        rotY(pose, yaw);
        part(MESH, "Pivot", pose, buffers, TEX_PIVOT, light, overlay);
        pose.popPose();

        pose.pushPose();
        rotY(pose, yaw);
        pose.translate(0, -1, 0);
        rotX(pose, -(pitch + 90));
        pose.translate(0, 1, 0);
        part(MESH, "Laser", pose, buffers, TEX_LASER, light, overlay);
        pose.popPose();

        if (tile.isOn) {
            pose.pushPose();
            pose.translate(nVec.x, nVec.y - 1, nVec.z);
            int range = (int) Math.ceil(vec.length() * 0.5);
            int seed = (int) time(tile, partial) * -25 % 360;
            for (int off : new int[]{0, 120, 240}) {
                TesrBeam.pront(pose, buffers, vec.x, vec.y, vec.z, TesrBeam.Wave.SPIRAL, TesrBeam.Beam.SOLID,
                        0xa00000, 0xa00000, seed + off, range * 2, 0.075F, 3, 0.025F);
            }
            pose.popPose();
        }

        pose.popPose();
    }
}
