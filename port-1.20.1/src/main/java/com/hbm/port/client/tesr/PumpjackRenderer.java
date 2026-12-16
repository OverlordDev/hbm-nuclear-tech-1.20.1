package com.hbm.port.client.tesr;

import com.hbm.port.machine.oil.PumpjackEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * Port of {@code RenderPumpjack}: Base, the Rotor rocking about (0, 1.5, -5.5), the Head
 * about (0, 3.5, -3.5), the Carriage bobbing by {@code -sin(rotation)}, and the original
 * untextured grey belt/rod quads (drawn through {@code debugQuads} instead of the immediate
 * Tessellator). Rotation comes from the synced client ticked {@code prevRot/rot}.
 */
final class PumpjackRenderer extends Render3BaseRenderer<PumpjackEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/pumpjack.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/pumpjack.png");

    /** 1.7.10 {@code Vec3.rotateAroundX}: returns the rotated (y, z). */
    private static double[] rotateX(double y, double z, double radians) {
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        return new double[]{y * cos + z * sin, z * cos - y * sin};
    }

    private static void vertex(VertexConsumer out, PoseStack pose, double x, double y, double z, float r, float g, float b) {
        Matrix4f matrix = pose.last().pose();
        out.vertex(matrix, (float) x, (float) y, (float) z).color(r, g, b, 1F).endVertex();
    }

    @Override
    public void render(PumpjackEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 90, 270, 180, 0);
        float rotation = (float) lerp(tile.prevRot, tile.rot, partial);
        double rotationRad = Math.toRadians(rotation);

        part(MESH, "Base", pose, buffers, TEX, light, overlay);

        pose.pushPose();
        pose.translate(0D, 1.5D, -5.5D);
        rotX(pose, rotation - 90F);
        pose.translate(0D, -1.5D, 5.5D);
        part(MESH, "Rotor", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.pushPose();
        pose.translate(0D, 3.5D, -3.5D);
        rotX(pose, Math.toDegrees(Math.sin(rotationRad)) * 0.25D);
        pose.translate(0D, -3.5D, 3.5D);
        part(MESH, "Head", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.pushPose();
        pose.translate(0D, -Math.sin(rotationRad), 0D);
        part(MESH, "Carriage", pose, buffers, TEX, light, overlay);
        pose.popPose();

        // Belt: 1.7.10 Tessellator with lighting, culling and textures disabled.
        double[] backPos = rotateX(0D, -2D, -Math.sin(rotationRad) * 0.25D);
        double[] rot = rotateX(0.5D, 0D, -Math.toRadians(rotation - 90D));

        VertexConsumer out = buffers.getBuffer(RenderType.debugQuads());
        for (int i = -1; i <= 1; i += 2) {
            double x = 0.53125D * i;
            vertex(out, pose, x, 1.5D + rot[0], -5.5D + rot[1] - 0.0625D, 0.5F, 0.5F, 0.5F);
            vertex(out, pose, x, 1.5D + rot[0], -5.5D + rot[1] + 0.0625D, 0.5F, 0.5F, 0.5F);
            vertex(out, pose, x, 3.5D + backPos[0], -3.5D + backPos[1] + 0.0625D, 0.5F, 0.5F, 0.5F);
            vertex(out, pose, x, 3.5D + backPos[0], -3.5D + backPos[1] - 0.0625D, 0.5F, 0.5F, 0.5F);
        }

        double pd = 0.03125D;
        double width = 0.25D;
        double height = -Math.sin(rotationRad);
        for (int i = -1; i <= 1; i += 2) {
            double pRot = -(Math.sin(rotationRad) * 0.25D);
            double[] frontPos = rotateX(0D, 1D, pRot);
            double dist = 0.03125D;
            double[] frontRad = rotateX(0D, 2.5D + dist, pRot);
            double cutlet = 360D / 32D;
            frontRad = rotateX(frontRad[0], frontRad[1], -Math.toRadians(cutlet * -3D));
            for (int j = 0; j < 4; j++) {
                double sumY = frontPos[0] + frontRad[0];
                double sumZ = frontPos[1] + frontRad[1];
                if (frontRad[0] < 0D) sumZ = 3.5D + dist * 0.5D;
                vertex(out, pose, (width - pd) * i, 3.5D + sumY, -3.5D + sumZ, 0.2F, 0.2F, 0.2F);
                vertex(out, pose, (width + pd) * i, 3.5D + sumY, -3.5D + sumZ, 0.2F, 0.2F, 0.2F);

                frontRad = rotateX(frontRad[0], frontRad[1], -Math.toRadians(cutlet));
                sumY = frontPos[0] + frontRad[0];
                sumZ = frontPos[1] + frontRad[1];
                if (frontRad[0] < 0D) sumZ = 3.5D + dist * 0.5D;
                vertex(out, pose, (width + pd) * i, 3.5D + sumY, -3.5D + sumZ, 0.2F, 0.2F, 0.2F);
                vertex(out, pose, (width - pd) * i, 3.5D + sumY, -3.5D + sumZ, 0.2F, 0.2F, 0.2F);
            }

            double sumY = frontPos[0] + frontRad[0];
            double sumZ = frontPos[1] + frontRad[1];
            if (frontRad[0] < 0D) sumZ = 3.5D + dist * 0.5D;
            vertex(out, pose, (width + pd) * i, 3.5D + sumY, -3.5D + sumZ, 0.2F, 0.2F, 0.2F);
            vertex(out, pose, (width - pd) * i, 3.5D + sumY, -3.5D + sumZ, 0.2F, 0.2F, 0.2F);
            vertex(out, pose, (width - pd) * i, 2D + height, 0D, 0.2F, 0.2F, 0.2F);
            vertex(out, pose, (width + pd) * i, 2D + height, 0D, 0.2F, 0.2F, 0.2F);
        }

        double p = 0.03125D;
        vertex(out, pose, p, height + 1.5D, p, 0.2F, 0.2F, 0.2F);
        vertex(out, pose, -p, height + 1.5D, -p, 0.2F, 0.2F, 0.2F);
        vertex(out, pose, -p, 0.75D, -p, 0.2F, 0.2F, 0.2F);
        vertex(out, pose, p, 0.75D, p, 0.2F, 0.2F, 0.2F);
        vertex(out, pose, -p, height + 1.5D, p, 0.2F, 0.2F, 0.2F);
        vertex(out, pose, p, height + 1.5D, -p, 0.2F, 0.2F, 0.2F);
        vertex(out, pose, p, 0.75D, -p, 0.2F, 0.2F, 0.2F);
        vertex(out, pose, -p, 0.75D, p, 0.2F, 0.2F, 0.2F);

        pose.popPose();
    }
}
