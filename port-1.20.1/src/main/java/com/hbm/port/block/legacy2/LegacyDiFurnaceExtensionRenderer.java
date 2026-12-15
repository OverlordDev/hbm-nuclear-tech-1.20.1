package com.hbm.port.block.legacy2;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Port of {@code com.hbm.render.block.RenderDiFurnaceExtension}: draws the original
 * {@code models/blocks/difurnace_extension.obj} groups Top, Bottom and Side with the block's
 * {@code difurnace_top_off_alt}, {@code brick_fire} and {@code difurnace_extension} textures.
 * World geometry is translated by (0.5, 0, 0.5), matching the original
 * {@code addTranslation(x + 0.5F, y, z + 0.5F)}. The same mesh is used for the item renderer.
 */
public final class LegacyDiFurnaceExtensionRenderer implements BlockEntityRenderer<LegacyDiFurnaceExtensionEntity> {
    private record Vertex(Vector3f pos, Vector3f uv, Vector3f normal) { }
    private static final Map<String, String> TEXTURES = Map.of(
            "Top", "difurnace_top_off_alt", "Bottom", "brick_fire", "Side", "difurnace_extension");
    private static Map<String, List<Vertex>> model;

    static IClientItemExtensions extensions() {
        return new IClientItemExtensions() {
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { return ItemRenderer.INSTANCE; }
        };
    }

    private static Map<String, List<Vertex>> read() {
        Map<String, List<Vertex>> parts = new LinkedHashMap<>();
        List<Vector3f> points = new ArrayList<>(), coords = new ArrayList<>(), normals = new ArrayList<>();
        ResourceLocation path = new ResourceLocation("hbm", "models/blocks/difurnace_extension.obj");
        try (var reader = Minecraft.getInstance().getResourceManager().openAsReader(path)) {
            String part = "";
            for (String line; (line = reader.readLine()) != null; ) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] f = line.split("\\s+");
                switch (f[0]) {
                    case "o" -> part = f[1];
                    case "v", "vt", "vn" -> {
                        Vector3f vector = new Vector3f(Float.parseFloat(f[1]), Float.parseFloat(f[2]), f.length > 3 ? Float.parseFloat(f[3]) : 0);
                        (f[0].equals("v") ? points : f[0].equals("vt") ? coords : normals).add(vector);
                    }
                    case "f" -> {
                        List<Vertex> vertices = parts.computeIfAbsent(part, key -> new ArrayList<>());
                        Vertex[] face = new Vertex[f.length - 1];
                        for (int i = 1; i < f.length; i++) {
                            String[] indices = f[i].split("/");
                            face[i - 1] = new Vertex(points.get(Integer.parseInt(indices[0]) - 1),
                                    coords.get(Integer.parseInt(indices[1]) - 1), normals.get(Integer.parseInt(indices[2]) - 1));
                        }
                        for (int i = 1; i < face.length - 1; i++) {
                            vertices.add(face[0]);
                            vertices.add(face[i]);
                            vertices.add(face[i + 1]);
                        }
                    }
                    default -> { }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return parts;
    }

    private static Map<String, List<Vertex>> model() {
        if (model == null) model = read();
        return model;
    }

    private static void renderParts(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);
        Matrix4f matrix = pose.last().pose();
        for (Map.Entry<String, String> entry : TEXTURES.entrySet()) {
            List<Vertex> vertices = model().get(entry.getKey());
            if (vertices == null) continue;
            var out = buffers.getBuffer(RenderType.entityCutoutNoCull(new ResourceLocation("hbm", "textures/block/" + entry.getValue() + ".png")));
            for (Vertex v : vertices) {
                out.vertex(matrix, v.pos.x, v.pos.y, v.pos.z).color(255, 255, 255, 255).uv(v.uv.x, 1.0F - v.uv.y)
                        .overlayCoords(overlay).uv2(light).normal(pose.last().normal(), v.normal.x, v.normal.y, v.normal.z).endVertex();
            }
        }
        pose.popPose();
    }

    @Override public void render(LegacyDiFurnaceExtensionEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        renderParts(pose, buffers, light, overlay);
    }

    private static final class ItemRenderer extends BlockEntityWithoutLevelRenderer {
        static final ItemRenderer INSTANCE = new ItemRenderer();

        ItemRenderer() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        }

        @Override public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            pose.pushPose();
            pose.translate(0.5D, 0.5D, 0.5D);
            if (context == ItemDisplayContext.GUI) {
                pose.mulPose(Axis.YP.rotationDegrees(225.0F));
                pose.mulPose(Axis.XP.rotationDegrees(30.0F));
                pose.scale(0.625F, 0.625F, 0.625F);
            } else if (context == ItemDisplayContext.GROUND) {
                pose.scale(0.25F, 0.25F, 0.25F);
            } else {
                pose.mulPose(Axis.YP.rotationDegrees(180.0F));
                pose.scale(0.5F, 0.5F, 0.5F);
            }
            pose.translate(-0.5D, -0.5D, -0.5D);
            renderParts(pose, buffers, light, overlay);
            pose.popPose();
        }
    }
}
