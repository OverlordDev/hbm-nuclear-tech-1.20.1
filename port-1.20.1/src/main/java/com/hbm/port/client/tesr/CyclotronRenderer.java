package com.hbm.port.client.tesr;

import com.hbm.port.machine.cyclotron.CyclotronEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderCyclotron}: the Body plus the four plug sockets B1..B4, each bound to
 * its filled or empty texture by {@code getPlug(0..3)} exactly as the original. When all four
 * plugs are in, the original draws the motto ring with the standard galactic font renderer in
 * additive blend; 1.20.1 exposes no public galactic font, so the ring is drawn with the
 * default font in normal blending (same per-character spiral math, time rotation and color),
 * which changes the glyphs and blending but keeps the geometry. The render was not verified
 * in a running client.
 */
final class CyclotronRenderer extends TesrRenderer<CyclotronEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/cyclotron.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/cyclotron.png");
    private static final String[] PARTS = {"B1", "B2", "B3", "B4"};
    private static final String[] EMPTY = {"cyclotron_ashes", "cyclotron_book", "cyclotron_gavel", "cyclotron_coin"};
    private static final String[] FILLED = {"cyclotron_ashes_filled", "cyclotron_book_filled", "cyclotron_gavel_filled", "cyclotron_coin_filled"};
    private static final String MOTTO = "plures necat crapula quam gladius";

    @Override
    public void render(CyclotronEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);

        part(MESH, "Body", pose, buffers, TEX, light, overlay);

        boolean plugged = true;
        for (int i = 0; i < 4; i++) {
            boolean plug = tile.getPlug(i);
            plugged &= plug;
            part(MESH, PARTS[i], pose, buffers, tex("textures/models/machines/" + (plug ? FILLED[i] : EMPTY[i]) + ".png"), light, overlay);
        }

        if (plugged) {
            pose.pushPose();
            rotY(pose, System.currentTimeMillis() * 0.025 % 360);
            pose.translate(0, 2, 0);
            rotX(pose, 180);
            Font font = Minecraft.getInstance().font;
            float rot = 0F;
            for (char c : MOTTO.toCharArray()) {
                pose.pushPose();
                rotY(pose, rot);
                rot -= font.width(String.valueOf(c)) * 2F;
                pose.translate(2.75, 0, 0);
                rotY(pose, -90);
                pose.scale(0.1F, 0.1F, 0.1F);
                font.drawInBatch(String.valueOf(c), 0, 0, 0x600060, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, FULL);
                pose.popPose();
            }
            pose.popPose();
        }

        pose.popPose();
    }
}
