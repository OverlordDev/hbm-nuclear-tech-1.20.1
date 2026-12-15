package com.hbm.port.block.soyuz;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = "hbm", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SoyuzRenderer implements BlockEntityRenderer<SoyuzInventory> {
    private record Vertex(Vector3f pos, Vector3f uv, Vector3f normal) { }
    private static final Map<String, Map<String, List<Vertex>>> MODELS = new HashMap<>();
    private static final String LAMBDA = "machines/launchpad_lambda", SOYUZ = "machines/launchpad_soyuz";

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(SoyuzRegistration.TILE.get(), context -> new SoyuzRenderer());
        event.registerEntityRenderer(SoyuzRegistration.LAMBDA_FLIGHT.get(), Flying::new);
        event.registerEntityRenderer(SoyuzRegistration.SOYUZ_FLIGHT.get(), Flying::new);
        event.registerEntityRenderer(SoyuzRegistration.DESCENT.get(), Flying::new);
    }

    // Blender exports use global 1-based indices and separate named objects for each moving part.
    private static Map<String, List<Vertex>> read(String name) {
        Map<String, List<Vertex>> parts = new LinkedHashMap<>();
        List<Vector3f> points = new ArrayList<>(), coords = new ArrayList<>(), normals = new ArrayList<>();
        String part = "";
        var path = new ResourceLocation("hbm", "models/" + name + ".obj");
        try (var reader = Minecraft.getInstance().getResourceManager().openAsReader(path)) {
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                String[] f = line.split("\\s+");
                switch (f[0]) {
                    case "o" -> part = f[1];
                    case "v", "vn", "vt" -> {
                        var vector = new Vector3f(Float.parseFloat(f[1]), Float.parseFloat(f[2]), f.length > 3 ? Float.parseFloat(f[3]) : 0);
                        (f[0].equals("v") ? points : f[0].equals("vt") ? coords : normals).add(vector);
                    }
                    case "f" -> {
                        var vertices = parts.computeIfAbsent(part, key -> new ArrayList<>());
                        for (int i = 1; i <= 4; i++) {
                            String[] indices = f[Math.min(i, f.length - 1)].split("/");
                            vertices.add(new Vertex(points.get(Integer.parseInt(indices[0])-1), coords.get(Integer.parseInt(indices[1])-1),
                                    normals.get(Integer.parseInt(indices[2])-1)));
                        }
                    }
                }
            }
        } catch (IOException e) { throw new UncheckedIOException(e); }
        return parts;
    }

    private static ResourceLocation texture(String name) { return new ResourceLocation("hbm", "textures/models/" + name + ".png"); }

    private record Draw(PoseStack pose, MultiBufferSource buffers, int light) {
        void part(String model, String group, String image) {
            var out = buffers.getBuffer(RenderType.entityCutoutNoCull(texture(image)));
            var matrix = pose.last();
            MODELS.computeIfAbsent(model, SoyuzRenderer::read).forEach((name, vertices) -> {
                if (group != null && !name.equals(group)) return;
                for (Vertex v : vertices) {
                    out.vertex(matrix.pose(), v.pos.x, v.pos.y, v.pos.z).color(255, 255, 255, 255).uv(v.uv.x, 1 - v.uv.y)
                            .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(matrix.normal(), v.normal.x, v.normal.y, v.normal.z).endVertex();
                }
            });
        }

        void rocket(int skin) {
            String folder = skin == 2 ? "soyuz_authentic/" : skin == 1 ? "soyuz_luna/" : "soyuz/";
            for (String group : MODELS.computeIfAbsent("soyuz", SoyuzRenderer::read).keySet()) {
                String base = group.split("\\.")[0].toLowerCase(Locale.ROOT);
                part("soyuz", group, base.equals("memento") ? "soyuz/memento" : folder + (base.equals("boosterengines") ? "mainengines" : base));
            }
        }

        void pivot(double y, double z, float angle) {
            pose.translate(0, y, z);
            pose.mulPose(Axis.XP.rotationDegrees(angle));
            pose.translate(0, -y, -z);
        }

        void lambda(LambdaPadEntity pad, float[] a, float rotation) {
            part(LAMBDA, "Silo", LAMBDA);
            for (int side : new int[]{1, -1}) {
                pose.pushPose();
                pose.translate(0, 0, side*a[0]);
                part(LAMBDA, side == 1 ? "DoorLeft" : "DoorRight", LAMBDA);
                pose.popPose();
            }
            pose.pushPose();
            pose.translate(0, a[1] - 25, 0);
            part(LAMBDA, "Erector", LAMBDA);
            pivot(13.25, 0, a[2]);
            part(LAMBDA, "Rotor", LAMBDA);
            for (int side : new int[]{1, -1}) for (boolean upper : new boolean[]{true, false}) {
                pose.pushPose();
                String suffix = (upper ? "Upper" : "Lower") + (side == 1 ? 1 : 2);
                double y = upper ? 19.75 : 6.75;
                pose.translate(side*3.5, y, 0);
                pose.mulPose(Axis.ZP.rotationDegrees((upper ? -side : side)*a[3]));
                pose.translate(-side*3.5, -y, 0);
                part(LAMBDA, "Pivot" + suffix, LAMBDA);
                pose.translate(side*a[4], 0, 0);
                part(LAMBDA, "Clamp" + suffix, LAMBDA);
                pose.popPose();
            }
            if (pad.erected) pose.popPose();
            if (pad.erected || pad.erecting) {
                pose.translate(0, 2, 0);
                pose.mulPose(Axis.YP.rotationDegrees(-rotation));
                part("lambda_rocket", null, "lambda_rocket");
            }
            if (!pad.erected) pose.popPose();
        }

        void soyuz(SoyuzPadEntity pad, float[] a, float rotation) {
            pose.translate(-4, 0, -4);
            part(SOYUZ, "Launchpad", SOYUZ);
            for (int i = 0; i < 5; i++) {
                pose.pushPose();
                pose.translate(0, 0, (1-a[i])*(i == 4 ? 3 : 4.5));
                part(SOYUZ, "Strut" + (i+1), SOYUZ);
                pose.popPose();
            }
            pose.pushPose();
            float carriage = (1-a[5])*19.5F, rotor = (1-a[6])*180;
            pose.translate(0, 0, -carriage);
            pivot(1.5, -32, -a[7]);
            part(SOYUZ, "Carriage", SOYUZ);
            double[] forward = {17,19,29,31}, side = {6.75,5.25,-5.25,-6.75};
            for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) {
                pose.pushPose();
                pose.translate(side[j], 0, -forward[i]);
                pose.mulPose(Axis.YP.rotationDegrees(carriage * 360 / Mth.PI * (j%2 == 0 ? 1 : -1)));
                pose.translate(-side[j], 0, forward[i]);
                part(SOYUZ, "Wheel_" + (i+1) + "_" + (j+1), SOYUZ);
                pose.popPose();
            }
            pivot(24.5, -18, -rotor);
            part(SOYUZ, "Rotor", SOYUZ);
            pivot(24.5, -6, rotor);
            part(SOYUZ, "Mount", SOYUZ);
            boolean locked = pad.soyuzStatus == SoyuzPadEntity.SoyuzStatus.LAUNCHING;
            if (locked) pose.popPose();
            if (pad.hasRocketLoaded() && pad.soyuzStatus != SoyuzPadEntity.SoyuzStatus.ABSENT) {
                pose.translate(0, 4, 0);
                pose.mulPose(Axis.YP.rotationDegrees(-rotation));
                rocket(PadEntity.skin(pad.getItem(0)));
            }
            if (!locked) pose.popPose();
        }

        void legacy(PadEntity pad, float partial) {
            pose.translate(0, -4, 0);
            float angle = pad.starting && pad.countdown < 20 ? (20 - pad.countdown + partial)*45/20 : pad.hasRocketLoaded() ? 0 : 45;
            for (String name : List.of("legs", "table", "tower_base", "support_base", "tower", "support")) {
                pose.pushPose();
                if (name.equals("tower")) pivot(5.5, 5.5, angle);
                if (name.equals("support")) pivot(5.5, -6.5, -angle);
                part("launch_table/soyuz_launcher_" + name, null, "soyuz_launcher/launcher_" + (name.equals("legs") ? "leg" : name));
                pose.popPose();
            }
            if (pad.hasRocketLoaded()) {
                pose.translate(0, 5, 0);
                rocket(PadEntity.skin(pad.getItem(0)));
            }
        }
    }

    @Override public int getViewDistance() { return 256; }
    @Override public void render(SoyuzInventory tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Draw draw = new Draw(pose, buffers, light);
        pose.pushPose();
        pose.translate(.5, 0, .5);
        if (tile.layout == Layout.CAPSULE) {
            pose.translate(0, -.25, 0);
            pose.mulPose(Axis.YP.rotationDegrees(-25));
            pose.mulPose(Axis.ZP.rotationDegrees(15));
            boolean rusted = tile.getBlockState().getValue(SoyuzBlock.Capsule.RUSTED);
            draw.part("soyuz_lander", "Capsule", rusted ? "soyuz_capsule/soyuz_lander_rust" : "soyuz_capsule/soyuz_lander");
        } else if (tile instanceof PadEntity pad) {
            PadSound.update(pad);
            float rotation = switch (tile.getBlockState().getValue(SoyuzBlock.FACING)) {
                case NORTH -> 90; case WEST -> 180; case SOUTH -> 270; default -> 0;
            };
            float[] a = new float[pad.positions.length];
            for (int i = 0; i < a.length; i++) a[i] = Mth.lerp(partial, pad.previous[i], pad.positions[i]);
            if (tile.layout != Layout.LEGACY) pose.mulPose(Axis.YP.rotationDegrees(rotation));
            if (pad instanceof LambdaPadEntity lambda) draw.lambda(lambda, a, rotation);
            else if (pad instanceof SoyuzPadEntity soyuz) draw.soyuz(soyuz, a, rotation);
            else draw.legacy(pad, partial);
        }
        pose.popPose();
    }

    private static final class Flying extends EntityRenderer<Flight> {
        Flying(EntityRendererProvider.Context context) { super(context); }
        @Override public ResourceLocation getTextureLocation(Flight flight) { return texture("lambda_rocket"); }
        @Override public void render(Flight flight, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            Draw draw = new Draw(pose, buffers, light);
            if (flight.getType() == SoyuzRegistration.DESCENT.get()) {
                double time = (flight.level().getGameTime() * 0.05) % (2 * Math.PI) + partial * 0.05;
                pose.pushPose();
                pose.translate(0, 7, 0);
                pose.mulPose(Axis.ZP.rotationDegrees((float) (5 * Math.sin(time))));
                pose.mulPose(Axis.XP.rotationDegrees((float) (5 * Math.sin(time + Math.PI * 0.5))));
                pose.translate(0, -7, 0);
                draw.part("soyuz_lander", "Capsule", "soyuz_capsule/soyuz_lander");
                draw.part("soyuz_lander", "Chute", "soyuz_capsule/soyuz_chute");
                pose.popPose();
            } else if (flight.getType() == SoyuzRegistration.LAMBDA_FLIGHT.get()) draw.part("lambda_rocket", null, "lambda_rocket");
            else draw.rocket(flight.skin());
        }
    }
}
