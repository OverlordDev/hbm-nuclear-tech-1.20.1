package com.hbm.port.client.tesr;

import com.hbm.port.machine.battery.BatteryReddEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderBatteryREDD} (the FEnSU): Base, the spinning Wheel with full-bright
 * Lights, the yellow blur quads swept by the wheel, the pulsing Plasma with its sparkle
 * layer (within 100 blocks), and the corner zap beams while running. The port entity keeps
 * only {@code getSpeed()}; the wheel angle is therefore {@code time * speed} instead of an
 * integrated counter (it will jump when the speed changes). HDR sparkle colors above 1.0
 * clamp in the 1.20.1 vertex color. Texture-matrix scrolls become UV offsets, and the
 * original's geometry translations for the plasma layers are kept.
 */
final class BatteryReddRenderer extends TesrRenderer<BatteryReddEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/fensu2.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/fensu2.png");
    private static final ResourceLocation TEX_PLASMA = tex("textures/models/fusion/plasma.png");
    private static final ResourceLocation TEX_SPARKLE = tex("textures/models/fusion/plasma_sparkle.png");

    @Override
    public void render(BatteryReddEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        faceY(pose, facing(tile.getBlockState()), 270, 90, 0, 180);

        part(MESH, "Base", pose, buffers, TEX, light, overlay);

        float speed = tile.getSpeed();
        double rot = time(tile, partial) * speed;

        pose.pushPose();
        pose.translate(0, 5.5, 0);
        rotX(pose, rot);
        pose.translate(0, -5.5, 0);
        part(MESH, "Wheel", pose, buffers, TEX, light, overlay);
        part(MESH, "Lights", pose, buffers, TEX, FULL, overlay);
        blur(pose, buffers, speed);
        sparkle(tile, pose, buffers, light, overlay, speed);
        pose.popPose();

        if (speed > 0) zaps(tile, pose, buffers);

        pose.popPose();
    }

    private void blur(PoseStack pose, MultiBufferSource buffers, float speed) {
        double len = 4.25D;
        double width = 0.125D;
        double span = speed * 0.75;
        if (span <= 0) return;
        VertexConsumer out = buffers.getBuffer(TesrBeam.SOLID_TYPE);
        for (int j = -1; j <= 1; j += 2) {
            double xOffset = 0.8125 * j;
            for (int i = 0; i < 8; i++) {
                double angle = i * 45D;
                float[][] alphas = {{0.75F, 0.5F}, {0.5F, 0.25F}, {0.25F, 0F}};
                for (float[] pair : alphas) {
                    double[] v1 = rotXVec(angle, len, width);
                    double[] v2 = rotXVec(angle, len, -width);
                    angle += span;
                    double[] v3 = rotXVec(angle, len, -width);
                    double[] v4 = rotXVec(angle, len, width);
                    blurVertex(out, pose, xOffset, v1, pair[0]);
                    blurVertex(out, pose, xOffset, v2, pair[0]);
                    blurVertex(out, pose, xOffset, v3, pair[1]);
                    blurVertex(out, pose, xOffset, v4, pair[1]);
                }
            }
        }
    }

    private static double[] rotXVec(double degrees, double len, double width) {
        double rad = Math.toRadians(degrees);
        double y = Math.cos(rad), z = Math.sin(rad);
        return new double[]{y * len - y * width, z * len - z * width};
    }

    private static void blurVertex(VertexConsumer out, PoseStack pose, double x, double[] yz, float alpha) {
        int a = (int) (alpha * 255) << 24;
        out.vertex(pose.last().pose(), (float) x, (float) yz[0], (float) yz[1]).color(a | 0xFFFF00)
                .uv(0, 0).overlayCoords(0).uv2(FULL).normal(pose.last().normal(), 0, 1, 0).endVertex();
    }

    private void sparkle(BatteryReddEntity tile, PoseStack pose, MultiBufferSource buffers, int light, int overlay, float speed) {
        long ms = System.currentTimeMillis();
        float alpha = 0.45F + (float) (Math.sin(ms / 1000D) * 0.15F);
        float alphaMult = speed / 15F;
        double mainOsc = sps(ms / 1000D) % 1D;
        double sparkleSpin = ms / 250D * -1 % 1D;
        double sparkleOsc = Math.sin(ms / 1000D) * 0.5D % 1D;

        pose.pushPose();
        pose.translate(0, mainOsc, 0);
        int color = ((int) (alpha * alphaMult * 255) << 24) | (255 << 16) | (64 << 8) | 191;
        MESH.draw("Plasma", pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(TEX_PLASMA)), FULL, overlay, color, 0F, (float) mainOsc);
        pose.popPose();

        var pos = tile.getBlockPos();
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        double distSq = camera.getPosition().distanceToSqr(pos.getX() + 0.5, pos.getY() + 2.5, pos.getZ() + 0.5);
        if (distSq < 100 * 100) {
            pose.pushPose();
            pose.translate(sparkleSpin, sparkleOsc, 0);
            int c = ((int) (0.75F * alphaMult * 255) << 24) | (255 << 16) | (128 << 8) | 255;
            MESH.draw("Plasma", pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(TEX_SPARKLE)), FULL, overlay, c, (float) sparkleSpin, (float) sparkleOsc);
            pose.popPose();
        }
    }

    private void zaps(BatteryReddEntity tile, PoseStack pose, MultiBufferSource buffers) {
        long gameTime = tile.getLevel() == null ? 0 : tile.getLevel().getGameTime();
        Random rand = new Random(gameTime / 5);
        rand.nextBoolean();
        int seed = (int) (System.currentTimeMillis() % 1000) / 50;
        double[][] corners = {{3.125, 5.5, 3.75, -1.375, -2.625, 3.75}, {-3.125, 5.5, 3.75, 1.375, -2.625, 3.75},
                {3.125, 5.5, -3.75, -1.375, -2.625, -3.75}, {-3.125, 5.5, -3.75, 1.375, -2.625, -3.75}};
        for (double[] c : corners) {
            if (!rand.nextBoolean()) continue;
            pose.pushPose();
            pose.translate(c[0], c[1], c[2]);
            TesrBeam.pront(pose, buffers, c[3], c[4], c[5], TesrBeam.Wave.RANDOM, TesrBeam.Beam.SOLID, 0x404040, 0x002040, seed, 15, 0.25F, 3, 0.0625F);
            TesrBeam.pront(pose, buffers, c[3], c[4], c[5], TesrBeam.Wave.RANDOM, TesrBeam.Beam.SOLID, 0x404040, 0x002040, seed, 1, 0F, 3, 0.0625F);
            pose.popPose();
        }
    }
}
