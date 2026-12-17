package com.hbm.port.block.radio;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

/** Client renderer for the six original Techne/OBJ machine models and the paintable OC cable. */
@Mod.EventBusSubscriber(modid = "hbm", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RadioRenderer implements BlockEntityRenderer<BlockEntity> {
    private record Vertex(Vector3f point, Vector3f uv, Vector3f normal) { }
    private static final Map<String, List<Vertex>> MODELS = new HashMap<>();
    private static final RadioRenderer INSTANCE = new RadioRenderer();

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        reg(event, RadioRegistration.BROADCASTER_ENTITY.get());
        reg(event, RadioRegistration.AUTOCAL_ENTITY.get());
        reg(event, RadioRegistration.TELEX_ENTITY.get());
        reg(event, RadioRegistration.RADIOBOX_ENTITY.get());
        reg(event, RadioRegistration.RADIOREC_ENTITY.get());
        reg(event, RadioRegistration.TAPE_RECORDER_ENTITY.get());
        reg(event, RadioRegistration.OC_CABLE_ENTITY.get());
    }

    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity> void reg(EntityRenderersEvent.RegisterRenderers event, BlockEntityType<T> type) {
        event.registerBlockEntityRenderer(type, context -> (BlockEntityRenderer<T>) INSTANCE);
    }

    static IClientItemExtensions extensions() {
        return new IClientItemExtensions() {
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { return ItemRenderer.INSTANCE; }
        };
    }

    private static final class ItemRenderer extends BlockEntityWithoutLevelRenderer {
        static final ItemRenderer INSTANCE = new ItemRenderer();
        ItemRenderer() { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels()); }

        @Override public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            if (!(stack.getItem() instanceof BlockItem item)) return;
            Block block = item.getBlock();
            pose.pushPose();
            pose.translate(.5, .5, .5);
            if (context == ItemDisplayContext.GUI) {
                pose.mulPose(Axis.XP.rotationDegrees(30));
                pose.mulPose(Axis.YP.rotationDegrees(45));
            }
            if (block == RadioRegistration.OC_CABLE.get()) {
                pose.translate(-.5, -.5, -.5);
                drawCable(pose, buffers, light, overlay, null, OcCableEntity.OCColors.LIGHTGRAY.color);
                pose.popPose();
                return;
            }
            float scale = block == RadioRegistration.AUTOCAL.get() ? 6.25F / 16 : block == RadioRegistration.TELEX.get() ? 6F / 16 : 5F / 16;
            pose.scale(scale, scale, scale);
            if (block == RadioRegistration.AUTOCAL.get()) pose.translate(-.5, -1.15, -.5);
            else if (block == RadioRegistration.TELEX.get()) pose.translate(-.5, -.6, -1);
            else if (block == RadioRegistration.TAPE_RECORDER.get()) pose.translate(-.5, -.6, -.5);
            else pose.translate(-.5, -.55, -.5);
            if (block == RadioRegistration.BROADCASTER.get()) drawBroadcaster(pose, buffers, light, overlay, 0);
            else if (block == RadioRegistration.RADIOREC.get()) drawRadioRec(pose, buffers, light, overlay, 0);
            else if (block == RadioRegistration.RADIOBOX.get()) drawRadiobox(pose, buffers, light, overlay, 0, false);
            else if (block == RadioRegistration.TAPE_RECORDER.get()) drawTape(pose, buffers, light, overlay, 0);
            else if (block == RadioRegistration.AUTOCAL.get()) drawObj(pose, buffers, light, overlay, "models/machines/autocal.obj", "textures/models/machines/autocal.png", 0);
            else if (block == RadioRegistration.TELEX.get()) drawObj(pose, buffers, light, overlay, "models/machines/telex.obj", "textures/models/machines/telex.png", 0);
            pose.popPose();
        }
    }

    @Override public int getViewDistance() { return 256; }

    @Override public boolean shouldRenderOffScreen(BlockEntity entity) {
        return entity instanceof BroadcasterEntity || entity instanceof RadioAutocalEntity || entity instanceof RadioTelexEntity;
    }

    @Override public void render(BlockEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = tile.getBlockState();
        Block block = state.getBlock();
        pose.pushPose();
        if (tile instanceof BroadcasterEntity || tile instanceof RadioRecEntity) {
            Direction facing = state.getValue(BroadcasterBlock.FACING);
            int degrees = switch (facing) {
                case WEST -> 90;
                case NORTH -> 180;
                case EAST -> 270;
                default -> 0;
            };
            if (tile instanceof BroadcasterEntity) drawBroadcaster(pose, buffers, light, overlay, degrees);
            else drawRadioRec(pose, buffers, light, overlay, degrees);
        } else if (tile instanceof RadioboxEntity box) {
            Direction facing = state.getValue(RadioboxBlock.FACING);
            int degrees = switch (facing) {
                case EAST -> 90;
                case SOUTH -> 180;
                case WEST -> 270;
                default -> 0;
            };
            drawRadiobox(pose, buffers, light, overlay, degrees, state.getValue(RadioboxBlock.ON));
        } else if (tile instanceof TapeRecorderEntity) {
            Direction facing = state.getValue(TapeRecorderBlock.FACING);
            int degrees = switch (facing) {
                case NORTH -> 90;
                case WEST -> 180;
                case SOUTH -> 270;
                default -> 0;
            };
            drawTape(pose, buffers, light, overlay, degrees);
        } else if (tile instanceof RadioAutocalEntity) {
            Direction facing = state.getValue(RadioAutocalBlock.FACING);
            int degrees = switch (facing) {
                case NORTH -> 90;
                case WEST -> 180;
                case SOUTH -> 270;
                default -> 0;
            };
            pose.translate(.5, 0, .5);
            pose.mulPose(Axis.YP.rotationDegrees(degrees));
            drawObj(pose, buffers, light, overlay, "models/machines/autocal.obj", "textures/models/machines/autocal.png", 0);
        } else if (tile instanceof RadioTelexEntity) {
            Direction facing = state.getValue(RadioTelexBlock.FACING);
            int degrees = switch (facing) {
                case NORTH -> 90;
                case WEST -> 180;
                case SOUTH -> 270;
                default -> 0;
            };
            pose.translate(.5, 0, .5);
            pose.mulPose(Axis.YP.rotationDegrees(degrees));
            drawObj(pose, buffers, light, overlay, "models/machines/telex.obj", "textures/models/machines/telex.png", 0);
        } else if (tile instanceof OcCableEntity cable) {
            drawCable(pose, buffers, com.hbm.port.client.tesr.OccludedLight.around(cable, light), overlay, cable.block, cable.getColor());
        }
        pose.popPose();
    }

    private static void drawBroadcaster(PoseStack pose, MultiBufferSource buffers, int light, int overlay, int degrees) {
        pose.pushPose();
        pose.translate(.5, 1.5, .5);
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.mulPose(Axis.YP.rotationDegrees(degrees));
        pose.scale(.0625F, .0625F, .0625F);
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(new ResourceLocation("hbm", "textures/models/model_broadcaster.png")));
        box(pose, out, light, overlay, 64, 32, -7, 14, -4, 0, 0, 0, 14, 10, 8, 0, 0, 0);
        box(pose, out, light, overlay, 64, 32, -5, 11, -1, 0, 0, 0, 2, 3, 2, 4, 21, 0);
        box(pose, out, light, overlay, 64, 32, -4.5F, 0, -0.5F, 0, 0, 0, 1, 11, 1, 0, 18, 0);
        box(pose, out, light, overlay, 64, 32, 2, 12, -0.5F, 0, 0, 0, 3, 2, 1, 4, 18, 0);
        pose.popPose();
    }

    private static void drawRadioRec(PoseStack pose, MultiBufferSource buffers, int light, int overlay, int degrees) {
        pose.pushPose();
        pose.translate(.5, 1.5, .5);
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.mulPose(Axis.YP.rotationDegrees(degrees));
        pose.scale(.0625F, .0625F, .0625F);
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(new ResourceLocation("hbm", "textures/models/model_radio_receiver.png")));
        box(pose, out, light, overlay, 64, 32, -7, 14, -4, 0, 0, 0, 14, 10, 8, 0, 0, 0);
        box(pose, out, light, overlay, 64, 32, -5, 11, -1, 0, 0, 0, 2, 3, 2, 4, 21, 0);
        box(pose, out, light, overlay, 64, 32, -4.5F, 0, -0.5F, 0, 0, 0, 1, 11, 1, 0, 18, 0);
        box(pose, out, light, overlay, 64, 32, 2, 12, -0.5F, 0, 0, 0, 3, 2, 1, 4, 18, 0);
        pose.popPose();
    }

    private static void drawRadiobox(PoseStack pose, MultiBufferSource buffers, int light, int overlay, int degrees, boolean on) {
        pose.pushPose();
        pose.translate(.5, 1.5, .5);
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.mulPose(Axis.YP.rotationDegrees(degrees));
        pose.translate(0, 0, 1);
        pose.scale(.0625F, .0625F, .0625F);
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(new ResourceLocation("hbm", "textures/models/model_radio.png")));
        box(pose, out, light, overlay, 32, 32, -4, 9, -12, 0, 0, 0, 8, 14, 4, 0, 0, 0);
        box(pose, out, light, overlay, 32, 32, -3.5F, 9.5F, -12.5F, 0, 0, 0, 7, 13, 1, 0, 18, 0);
        box(pose, out, light, overlay, 32, 32, 4, 16, -10, 0, -1, -1, 2, 8, 2, 16, 18, on ? 160 : 20);
        pose.popPose();
    }

    private static void drawTape(PoseStack pose, MultiBufferSource buffers, int light, int overlay, int degrees) {
        pose.pushPose();
        pose.translate(.5, 0, .5);
        pose.mulPose(Axis.YP.rotationDegrees(degrees));
        drawObj(pose, buffers, light, overlay, "models/blocks/taperecorder.obj", "textures/block/deco_tape_recorder.png", 0);
        pose.popPose();
    }

    private static void drawObj(PoseStack pose, MultiBufferSource buffers, int light, int overlay, String model, String texture, int color) {
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(new ResourceLocation("hbm", texture)));
        List<Vertex> vertices = MODELS.computeIfAbsent(model, RadioRenderer::readObj);
        for (Vertex v : vertices) {
            out.vertex(pose.last().pose(), v.point.x, v.point.y, v.point.z).color(color == 0 ? -1 : color | 0xff000000)
                    .uv(v.uv.x, 1 - v.uv.y).overlayCoords(overlay).uv2(light)
                    .normal(pose.last().normal(), v.normal.x, v.normal.y, v.normal.z).endVertex();
        }
    }

    private static List<Vertex> readObj(String path) {
        List<Vertex> out = new ArrayList<>();
        Map<String, List<Vector3f>> attributes = Map.of("v", new ArrayList<>(), "vt", new ArrayList<>(), "vn", new ArrayList<>());
        var file = new ResourceLocation("hbm", path);
        try (var reader = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
            for (String line; (line = reader.readLine()) != null;) {
                String[] f = line.trim().split("\\s+");
                switch (f[0]) {
                    case "v", "vt", "vn" -> attributes.get(f[0]).add(new Vector3f(Float.parseFloat(f[1]), Float.parseFloat(f[2]),
                            f.length > 3 ? Float.parseFloat(f[3]) : 0));
                    case "f" -> {
                        for (int i = 1; i <= 3; i++) {
                            String[] idx = f[i].split("/");
                            out.add(new Vertex(attributes.get("v").get(Integer.parseInt(idx[0]) - 1),
                                    attributes.get("vt").get(Integer.parseInt(idx[1]) - 1),
                                    attributes.get("vn").get(Integer.parseInt(idx[2]) - 1)));
                        }
                        out.add(out.get(out.size() - 1));
                    }
                    default -> { }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out;
    }

    private static void box(PoseStack pose, VertexConsumer out, int light, int overlay, int texW, int texH,
            float px, float py, float pz, float ox, float oy, float oz, float w, float h, float d, int u, int v, float rotXDeg) {
        float minX = ox, maxX = ox + w, minY = oy, maxY = oy + h, minZ = oz, maxZ = oz + d;
        double angle = Math.toRadians(-rotXDeg);
        double cos = Math.cos(angle), sin = Math.sin(angle);
        quad(pose, out, light, overlay, px, py, pz, cos, sin, texW, texH,
                minX, minY, minZ, maxX, minY, minZ, maxX, maxY, minZ, minX, maxY, minZ,
                0, 0, -1, u + d, v + d, u + d + w, v + d + h);
        quad(pose, out, light, overlay, px, py, pz, cos, sin, texW, texH,
                maxX, minY, maxZ, minX, minY, maxZ, minX, maxY, maxZ, maxX, maxY, maxZ,
                0, 0, 1, u + d + w + d, v + d, u + d + w + d + w, v + d + h);
        quad(pose, out, light, overlay, px, py, pz, cos, sin, texW, texH,
                minX, minY, maxZ, minX, minY, minZ, minX, maxY, minZ, minX, maxY, maxZ,
                -1, 0, 0, u + d + w, v + d, u + d + w + d, v + d + h);
        quad(pose, out, light, overlay, px, py, pz, cos, sin, texW, texH,
                maxX, minY, minZ, maxX, minY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ,
                1, 0, 0, u, v + d, u + d, v + d + h);
        quad(pose, out, light, overlay, px, py, pz, cos, sin, texW, texH,
                minX, maxY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, minX, maxY, maxZ,
                0, 1, 0, u + d, v, u + d + w, v + d);
        quad(pose, out, light, overlay, px, py, pz, cos, sin, texW, texH,
                minX, minY, maxZ, maxX, minY, maxZ, maxX, minY, minZ, minX, minY, minZ,
                0, -1, 0, u + d + w, v, u + d + w + w, v + d);
    }

    private static void quad(PoseStack pose, VertexConsumer out, int light, int overlay, float px, float py, float pz,
            double cos, double sin, int texW, int texH, float x1, float y1, float z1, float x2, float y2, float z2,
            float x3, float y3, float z3, float x4, float y4, float z4, float nx, float ny, float nz,
            float u1, float v1, float u2, float v2) {
        double rny = ny * cos - nz * sin;
        double rnz = ny * sin + nz * cos;
        techneVertex(pose, out, px, py, pz, x1, y1, z1, u1 / texW, v1 / texH, nx, (float) rny, (float) rnz, light, overlay, cos, sin);
        techneVertex(pose, out, px, py, pz, x2, y2, z2, u2 / texW, v1 / texH, nx, (float) rny, (float) rnz, light, overlay, cos, sin);
        techneVertex(pose, out, px, py, pz, x3, y3, z3, u2 / texW, v2 / texH, nx, (float) rny, (float) rnz, light, overlay, cos, sin);
        techneVertex(pose, out, px, py, pz, x4, y4, z4, u1 / texW, v2 / texH, nx, (float) rny, (float) rnz, light, overlay, cos, sin);
    }

    private static void techneVertex(PoseStack pose, VertexConsumer out, float px, float py, float pz,
            float x, float y, float z, float u, float v, float nx, float ny, float nz, int light, int overlay, double cos, double sin) {
        double ry = y * cos - z * sin;
        double rz = y * sin + z * cos;
        out.vertex(pose.last().pose(), (float) (px + x), (float) (py + ry), (float) (pz + rz)).color(-1)
                .uv(u, v).overlayCoords(overlay).uv2(light).normal(pose.last().normal(), nx, ny, nz).endVertex();
    }

    private static void drawCable(PoseStack pose, MultiBufferSource buffers, int light, int overlay, Block paint, int color) {
        if (paint != null) {
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(paint.defaultBlockState(), pose, buffers, light, overlay);
        } else {
            cube(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(new ResourceLocation("hbm", "textures/block/oc_cable_base.png"))),
                    light, overlay, 0, -1);
        }
        cube(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(new ResourceLocation("hbm", "textures/block/oc_cable_overlay.png"))),
                light, overlay, .001F, -1);
        cube(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(new ResourceLocation("hbm", "textures/block/oc_cable_color.png"))),
                light, overlay, .002F, 0xff000000 | color);
    }

    private static void cube(PoseStack pose, VertexConsumer out, int light, int overlay, float e, int color) {
        float a = -e, b = 1 + e;
        float[][] dirs = {{0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}};
        // simple full-cube quads with full texture UVs
        float[][] positions = {
                {a, a, b, b, a, b, b, b, b, a, b, b}, {b, a, a, a, a, a, a, b, a, b, b, a},
                {b, a, b, b, a, a, b, b, a, b, b, b}, {a, a, a, a, a, b, a, b, b, a, b, a},
                {a, b, b, b, b, b, b, b, a, a, b, a}, {a, a, a, b, a, a, b, a, b, a, a, b}
        };
        float[][] uvs = {{0, 1, 1, 1, 1, 0, 0, 0}};
        for (int f = 0; f < 6; f++) {
            float[] p = positions[f];
            for (int i = 0; i < 4; i++) {
                out.vertex(pose.last().pose(), p[i * 3], p[i * 3 + 1], p[i * 3 + 2]).color(color)
                        .uv(uvs[0][i * 2], uvs[0][i * 2 + 1]).overlayCoords(overlay).uv2(light)
                        .normal(pose.last().normal(), dirs[f][0], dirs[f][1], dirs[f][2]).endVertex();
            }
        }
    }
}
