package com.hbm.port.client.tesr;

import com.hbm.port.machine.fusion.FusionRecipes;
import com.hbm.port.machine.fusion.FusionTorusEntity;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderFusionTorus}: facing-less Torus body, Magnet turned by the
 * client-ticked {@code prevMagnet -> magnet}, the four connection Bolts parts
 * ([0] = Bolts2, [1] = Bolts4, [2] = Bolts3, [3] = Bolts1) and the three additive plasma
 * layers with the original wall-clock sine offsets, UV scroll and RGB recipe colours.
 * The original {@code tilted} foundation wobble has no port entity counterpart and is
 * omitted. The original texture-matrix V/U shifts become the OBJ draw's UV offsets.
 */
final class FusionTorusRenderer extends Render3BaseRenderer<FusionTorusEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/fusion/torus.obj");
    private static final ResourceLocation TEX = tex("textures/models/fusion/torus.png");
    private static final ResourceLocation PLASMA = tex("textures/models/fusion/plasma.png");
    private static final ResourceLocation PLASMA_GLOW = tex("textures/models/fusion/plasma_glow.png");
    private static final ResourceLocation PLASMA_SPARKLE = tex("textures/models/fusion/plasma_sparkle.png");

    private abstract static class PlasmaGlow extends RenderType {
        private static final Map<ResourceLocation, RenderType> CACHE = new HashMap<>();

        private PlasmaGlow() {
            super("hbm_tesr_plasma", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, false,
                    () -> { }, () -> { });
        }

        static RenderType of(ResourceLocation texture) {
            return CACHE.computeIfAbsent(texture, t -> create("hbm_tesr_plasma", DefaultVertexFormat.NEW_ENTITY,
                    VertexFormat.Mode.QUADS, 256, false, false,
                    CompositeState.builder()
                            .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                            .setTextureState(new TextureStateShard(t, false, false))
                            .setTransparencyState(LIGHTNING_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false)));
        }
    }

    @Override
    public void render(FusionTorusEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5D, 0D, 0.5D);

        part(MESH, "Torus", pose, buffers, TEX, light, overlay);

        pose.pushPose();
        rotY(pose, lerp(tile.prevMagnet, tile.magnet, partial));
        part(MESH, "Magnet", pose, buffers, TEX, light, overlay);
        pose.popPose();

        if (tile.connections[0]) part(MESH, "Bolts2", pose, buffers, TEX, light, overlay);
        if (tile.connections[1]) part(MESH, "Bolts4", pose, buffers, TEX, light, overlay);
        if (tile.connections[2]) part(MESH, "Bolts3", pose, buffers, TEX, light, overlay);
        if (tile.connections[3]) part(MESH, "Bolts1", pose, buffers, TEX, light, overlay);

        FusionRecipes.FusionRecipe recipe = FusionRecipes.byName(tile.recipe);
        if (tile.plasmaEnergy > 0 && recipe != null) {
            long time = System.currentTimeMillis() + tile.timeOffset;
            float alpha = 0.35F + (float) (Math.sin(time / 1000D) * 0.25F);
            float r = recipe.r;
            float g = recipe.g;
            float b = recipe.b;

            double mainOsc = sps(time / 1000D) % 1D;
            double glowOsc = Math.sin(time / 2000D) % 1D;
            double glowExtra = time / 10000D % 1D;
            double sparkleSpin = time / 500D * -1D % 1D;
            double sparkleOsc = Math.sin(time / 1000D) * 0.5D % 1D;

            var first = buffers.getBuffer(PlasmaGlow.of(PLASMA));
            MESH.draw("Plasma", pose.last(), first, FULL, overlay, argb(r, g, b, Math.round(alpha * 255F)),
                    0F, (float) mainOsc);

            Minecraft minecraft = Minecraft.getInstance();
            boolean near = true;
            if (minecraft.player != null) {
                near = minecraft.player.distanceToSqr(tile.getBlockPos().getX() + 0.5D,
                        tile.getBlockPos().getY() + 2.5D, tile.getBlockPos().getZ() + 0.5D) < 100D * 100D;
            }
            if (near) {
                var glow = buffers.getBuffer(PlasmaGlow.of(PLASMA_GLOW));
                MESH.draw("Plasma", pose.last(), glow, FULL, overlay,
                        argb(r * 2F, g * 2F, b * 2F, Math.round(alpha * 2F * 255F)),
                        0F, (float) (glowOsc + glowExtra));

                var sparkle = buffers.getBuffer(PlasmaGlow.of(PLASMA_SPARKLE));
                MESH.draw("Plasma", pose.last(), sparkle, FULL, overlay,
                        argb(r * 2F, g * 2F, b * 2F, 0xBF),
                        (float) sparkleSpin, (float) sparkleOsc);
            }
        }
        pose.popPose();
    }
}
