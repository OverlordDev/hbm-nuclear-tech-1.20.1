package com.hbm.port.client.tesr;

import com.hbm.port.machine.epresschamber.ExposureChamberEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Random;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderExposureChamber}: Chamber, the rotating Magnets, the full-bright Core
 * (bobbing on the original sine term, counter-rotating at half speed) and the arcing LINE
 * beams with the original RNG gating (Random seeded by {@code time / 8}, discard first draw,
 * 1-in-2 chance each for the three wall arcs). The port entity has no rotation counter; the
 * magnet rotation is derived as {@code (time * 10) % 720} while on (the original increments
 * by 10 per tick and wraps at 720), so it snaps to 0 when the chamber switches off.
 */
final class ExposureChamberRenderer extends TesrRenderer<ExposureChamberEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/exposure_chamber.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/exposure_chamber.png");

    @Override
    public void render(ExposureChamberEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        faceY(pose, facing(tile.getBlockState()), 90, 270, 180, 0);

        double time = time(tile, partial);
        part(MESH, "Chamber", pose, buffers, TEX, light, overlay);

        double rotation = tile.isOn ? (time * 10) % 720 : 0;

        pose.pushPose();
        rotY(pose, rotation);
        part(MESH, "Magnets", pose, buffers, TEX, light, overlay);
        pose.popPose();

        if (tile.isOn) {
            pose.pushPose();
            rotY(pose, rotation / 2);
            pose.translate(0, Math.sin((time % (Math.PI * 16)) * 0.125) * 0.0625, 0);
            part(MESH, "Core", pose, buffers, TEX, FULL, overlay);
            pose.popPose();

            long gameTime = tile.getLevel() == null ? 0 : tile.getLevel().getGameTime();
            Random rand = new Random(gameTime / 8);
            int color = gameTime % 8 >= 4 ? 0x80D0FF : 0xFFFFFF;
            int seed = (int) (System.currentTimeMillis() % 1000) / 50;
            rand.nextInt(2);
            if (rand.nextInt(2) == 0) beam(pose, buffers, 0, 3.675, -7.5, 0, 0, 5, color, seed);
            if (rand.nextInt(2) == 0) beam(pose, buffers, 1.1875, 2.5, -7.5, 0, 0, 5, color, seed);
            if (rand.nextInt(2) == 0) beam(pose, buffers, -1.1875, 2.5, -7.5, 0, 0, 5, color, seed);

            pose.pushPose();
            pose.translate(0, 1.75, 0);
            TesrBeam.pront(pose, buffers, 0, 1.5, 0, TesrBeam.Wave.RANDOM, TesrBeam.Beam.LINE, 0x80D0FF, 0xFFFFFF, seed, 10, 0.125F, 1, 0);
            TesrBeam.pront(pose, buffers, 0, 1.5, 0, TesrBeam.Wave.RANDOM, TesrBeam.Beam.LINE, 0x8080FF, 0xFFFFFF,
                    (int) (System.currentTimeMillis() + 5) / 50, 10, 0.125F, 1, 0);
            pose.popPose();

            pose.pushPose();
            pose.translate(0, 2.5, 0);
            int spin = (int) (System.currentTimeMillis() % 360);
            TesrBeam.pront(pose, buffers, 0, 0, -1, TesrBeam.Wave.SPIRAL, TesrBeam.Beam.LINE, 0xFFFF80, 0xFFFFFF, spin, 15, 0.125F, 1, 0);
            TesrBeam.pront(pose, buffers, 0, 0, -1, TesrBeam.Wave.SPIRAL, TesrBeam.Beam.LINE, 0xFF8080, 0xFFFFFF, spin + 180, 15, 0.125F, 1, 0);
            pose.popPose();
        }

        pose.popPose();
    }

    private static void beam(PoseStack pose, MultiBufferSource buffers, double x, double y, double z,
                             double sx, double sy, double sz, int color, int seed) {
        pose.pushPose();
        pose.translate(x, y, z);
        TesrBeam.pront(pose, buffers, sx, sy, sz, TesrBeam.Wave.RANDOM, TesrBeam.Beam.LINE, color, 0xFFFFFF, seed, 15, 0.125F, 1, 0);
        pose.popPose();
    }
}
