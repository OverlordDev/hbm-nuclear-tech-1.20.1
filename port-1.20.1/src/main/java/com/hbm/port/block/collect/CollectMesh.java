package com.hbm.port.block.collect;

import com.hbm.port.HbmPort;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

// Untextured faces (including PelletShine) use v//vn instead of v/vt/vn.
final class CollectMesh {
    private static final float[] NO_UV = {0, 0};
    private static final Map<String, CollectMesh> CACHE = new HashMap<>();
    private final Map<String, List<Vertex>> parts = new HashMap<>();
    private record Vertex(float[] point, float[] uv, float[] normal) { }

    static void reload() { CACHE.clear(); }
    static CollectMesh get(String file) { return CACHE.computeIfAbsent(file, CollectMesh::new); }

    private CollectMesh(String file) {
        var resource = ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "models/" + file + ".obj");
        List<float[]> points = new ArrayList<>(), uvs = new ArrayList<>(), normals = new ArrayList<>();
        List<Vertex> part = new ArrayList<>();
        try (var reader = Minecraft.getInstance().getResourceManager().openAsReader(resource)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.trim().split("\\s+");
                switch (fields[0]) {
                    case "o" -> part = parts.computeIfAbsent(fields[1], key -> new ArrayList<>());
                    case "v" -> points.add(vector(fields));
                    case "vn" -> normals.add(vector(fields));
                    case "vt" -> uvs.add(new float[]{Float.parseFloat(fields[1]), 1 - Float.parseFloat(fields[2])});
                    case "f" -> {
                        for (int i = 1; i <= 3; i++) {
                            String[] index = fields[i].split("/");
                            float[] uv = index[1].isEmpty() ? NO_UV : uvs.get(Integer.parseInt(index[1]) - 1);
                            part.add(new Vertex(points.get(Integer.parseInt(index[0]) - 1), uv,
                                    normals.get(Integer.parseInt(index[2]) - 1)));
                        }
                        // Entity render types consume quads. Degenerate the second triangle.
                        part.add(part.get(part.size() - 1));
                    }
                    default -> { }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static float[] vector(String[] fields) {
        return new float[]{Float.parseFloat(fields[1]), Float.parseFloat(fields[2]), Float.parseFloat(fields[3])};
    }

    void draw(String name, PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int color) {
        for (Vertex v : parts.get(name)) {
            buffer.vertex(pose.pose(), v.point[0], v.point[1], v.point[2]).color(color).uv(v.uv[0], v.uv[1])
                    .overlayCoords(overlay).uv2(light).normal(pose.normal(), v.normal[0], v.normal[1], v.normal[2]).endVertex();
        }
    }
}
