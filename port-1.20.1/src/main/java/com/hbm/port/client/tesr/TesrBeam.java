package com.hbm.port.client.tesr;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import java.util.Random;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

/**
 * Port of {@code com.hbm.render.util.BeamPronter}: the same skeleton yaw/pitch alignment
 * (180 degree flip, skeleton yaw, pitch minus 90 about X), the same SPIRAL/RANDOM spinner
 * points and the same SOLID four-quad layers / LINE polylines, drawn unlit at full brightness
 * (the original disables lighting and texture for beams). SOLID beams use an additive
 * untextured render type on the white texture, following the in-tree {@code CollectRenderer}
 * glow precedent; LINE beams use {@code RenderType.lines()}.
 */
final class TesrBeam {
    enum Wave { RANDOM, SPIRAL }
    enum Beam { SOLID, LINE }

    static final RenderType SOLID_TYPE = BeamGlow.create();

    private abstract static class BeamGlow extends RenderType {
        private BeamGlow() {
            super("hbm_tesr_beam", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, false, () -> { }, () -> { });
        }

        static RenderType create() {
            return RenderType.create("hbm_tesr_beam", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, false,
                    CompositeState.builder()
                            .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                            .setTextureState(new TextureStateShard(
                                    ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png"), false, false))
                            .setTransparencyState(LIGHTNING_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .createCompositeState(false));
        }
    }

    private TesrBeam() { }

    /** 1.7.10 {@code Vec3.rotateAroundY}: x' = x cos + z sin, z' = z cos - x sin. */
    private static double[] rotateAroundY(double x, double z, double radians) {
        double cos = Math.cos(radians), sin = Math.sin(radians);
        return new double[]{x * cos + z * sin, z * cos - x * sin};
    }

    static void pront(PoseStack pose, MultiBufferSource buffers, double sx, double sy, double sz,
                      Wave wave, Beam beam, int outerColor, int innerColor, int start, int segments,
                      float size, int layers, float thickness) {
        pose.pushPose();
        float sYaw = (float) (Math.atan2(sx, sz) * 180F / Math.PI);
        float sqrt = (float) Math.sqrt(sx * sx + sz * sz);
        float sPitch = (float) (Math.atan2(sy, sqrt) * 180F / Math.PI);
        pose.mulPose(Axis.YP.rotationDegrees(180F));
        pose.mulPose(Axis.YP.rotationDegrees(sYaw));
        pose.mulPose(Axis.XP.rotationDegrees(sPitch - 90F));

        double length = Math.sqrt(sx * sx + sy * sy + sz * sz);
        double segLength = segments > 0 ? length / segments : 0D;
        Random rand = new Random(start);
        VertexConsumer solid = beam == Beam.SOLID ? buffers.getBuffer(SOLID_TYPE) : null;
        VertexConsumer line = beam == Beam.LINE ? buffers.getBuffer(RenderType.lines()) : null;
        Vector3f prev = null;
        double lastX = 0, lastY = 0, lastZ = 0;

        for (int i = 0; i <= segments; i++) {
            double px = size, pz = 0;
            if (wave == Wave.SPIRAL) {
                double[] r = rotateAroundY(px, pz, Math.PI * start / 180F);
                px = r[0]; pz = r[1];
                r = rotateAroundY(px, pz, Math.PI * 45F / 180F * i);
                px = r[0]; pz = r[1];
            } else {
                double[] r = rotateAroundY(px, pz, Math.PI * 2 * rand.nextFloat());
                px = r[0]; pz = r[1];
                r = rotateAroundY(px, pz, Math.PI * 2 * rand.nextFloat());
                px = r[0]; pz = r[1];
            }
            // The original builds the point as unit(0,1,0)*seg*i + spinner; spinner.y is always 0.
            double pX = px, pY = segLength * i, pZ = pz;

            if (beam == Beam.LINE && prev != null) {
                Vector3f cur = new Vector3f((float) pX, (float) pY, (float) pZ);
                Vector3f normal = cur.sub(prev, new Vector3f()).normalize();
                var matrix = pose.last().pose();
                Vector3f a = matrix.transformPosition(prev, new Vector3f());
                Vector3f b = matrix.transformPosition(cur, new Vector3f());
                line.vertex(a.x, a.y, a.z).color(outerColor | 0xFF000000).normal(normal.x, normal.y, normal.z).endVertex();
                line.vertex(b.x, b.y, b.z).color(outerColor | 0xFF000000).normal(normal.x, normal.y, normal.z).endVertex();
            }

            if (beam == Beam.SOLID && i > 0) {
                float radius = layers > 0 ? thickness / layers : 0F;
                for (int j = 1; j <= layers; j++) {
                    float inter = layers > 1 ? (float) (j - 1) / (float) (layers - 1) : 0F;
                    int r1 = (outerColor & 0xFF0000) >> 16, g1 = (outerColor & 0x00FF00) >> 8, b1 = outerColor & 0x0000FF;
                    int r2 = (innerColor & 0xFF0000) >> 16, g2 = (innerColor & 0x00FF00) >> 8, b2 = innerColor & 0x0000FF;
                    int color = 0xFF000000 | ((int) (r1 + (r2 - r1) * inter) << 16)
                            | ((int) (g1 + (g2 - g1) * inter) << 8) | (int) (b1 + (b2 - b1) * inter);
                    float r = radius * j;
                    quad(solid, pose, lastX + r, lastY, lastZ + r, lastX + r, lastY, lastZ - r,
                            pX + r, pY, pZ - r, pX + r, pY, pZ + r, color);
                    quad(solid, pose, lastX - r, lastY, lastZ + r, lastX - r, lastY, lastZ - r,
                            pX - r, pY, pZ - r, pX - r, pY, pZ + r, color);
                    quad(solid, pose, lastX + r, lastY, lastZ + r, lastX - r, lastY, lastZ + r,
                            pX - r, pY, pZ + r, pX + r, pY, pZ + r, color);
                    quad(solid, pose, lastX + r, lastY, lastZ - r, lastX - r, lastY, lastZ - r,
                            pX - r, pY, pZ - r, pX + r, pY, pZ - r, color);
                }
            }

            prev = new Vector3f((float) pX, (float) pY, (float) pZ);
            lastX = pX; lastY = pY; lastZ = pZ;
        }

        if (beam == Beam.LINE) {
            var matrix = pose.last().pose();
            Vector3f a = matrix.transformPosition(new Vector3f(0, 0, 0), new Vector3f());
            Vector3f b = matrix.transformPosition(new Vector3f(0, (float) length, 0), new Vector3f());
            Vector3f normal = new Vector3f(0, 1, 0);
            line.vertex(a.x, a.y, a.z).color(innerColor | 0xFF000000).normal(normal.x, normal.y, normal.z).endVertex();
            line.vertex(b.x, b.y, b.z).color(innerColor | 0xFF000000).normal(normal.x, normal.y, normal.z).endVertex();
        }

        pose.popPose();
    }

    private static void quad(VertexConsumer out, PoseStack pose,
                             double x1, double y1, double z1, double x2, double y2, double z2,
                             double x3, double y3, double z3, double x4, double y4, double z4, int color) {
        vertex(out, pose, x1, y1, z1, color);
        vertex(out, pose, x2, y2, z2, color);
        vertex(out, pose, x3, y3, z3, color);
        vertex(out, pose, x4, y4, z4, color);
    }

    private static void vertex(VertexConsumer out, PoseStack pose, double x, double y, double z, int color) {
        out.vertex(pose.last().pose(), (float) x, (float) y, (float) z).color(color)
                .uv(0F, 0F).overlayCoords(0).uv2(15728640)
                .normal(pose.last().normal(), 0F, 1F, 0F).endVertex();
    }
}
