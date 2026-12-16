package com.hbm.port.block.rails;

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

/**
 * Wavefront loader for the original rail OBJ files. The original {@code HFRWavefrontObject}
 * flips V ({@code 1 - v}); triangles were drawn as degenerate quads by {@code ObjUtil}, which is
 * reproduced here for 1.20.1 quad vertex consumers.
 */
public final class RailMesh {
    private static final Map<String, RailMesh> CACHE = new HashMap<>();
    private record Vertex(float[] point, float[] uv, float[] normal) { }

    private final List<Vertex> all = new ArrayList<>();
    private final Map<String, List<Vertex>> parts = new HashMap<>();

    static void reload() {
        CACHE.clear();
    }

    public static RailMesh get(String file) {
        return CACHE.computeIfAbsent(file, RailMesh::new);
    }

    private RailMesh(String file) {
        ResourceLocation resource = ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "models/" + file + ".obj");
        List<float[]> points = new ArrayList<>();
        List<float[]> uvs = new ArrayList<>();
        List<float[]> normals = new ArrayList<>();
        List<Vertex> target = all;
        try (var reader = Minecraft.getInstance().getResourceManager().openAsReader(resource)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.trim().split("\\s+");
                switch (fields[0]) {
                    case "o" -> {
                        target = parts.computeIfAbsent(fields[1], key -> new ArrayList<>());
                    }
                    case "v" -> points.add(new float[] {Float.parseFloat(fields[1]), Float.parseFloat(fields[2]), Float.parseFloat(fields[3])});
                    case "vt" -> uvs.add(new float[] {Float.parseFloat(fields[1]), 1.0F - Float.parseFloat(fields[2])});
                    case "vn" -> normals.add(new float[] {Float.parseFloat(fields[1]), Float.parseFloat(fields[2]), Float.parseFloat(fields[3])});
                    case "f" -> {
                        List<Vertex> face = new ArrayList<>();
                        for (int i = 1; i < fields.length; i++) {
                            String[] index = fields[i].split("/");
                            float[] uv = index.length > 1 && !index[1].isEmpty() ? uvs.get(Integer.parseInt(index[1]) - 1) : new float[] {0, 0};
                            float[] normal = index.length > 2 && !index[2].isEmpty() ? normals.get(Integer.parseInt(index[2]) - 1) : new float[] {0, 1, 0};
                            face.add(new Vertex(points.get(Integer.parseInt(index[0]) - 1), uv, normal));
                        }
                        if (face.size() == 3) face.add(face.get(2));
                        for (Vertex v : face) {
                            all.add(v);
                            if (target != all) target.add(v);
                        }
                    }
                    default -> { }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public void draw(String part, PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay) {
        List<Vertex> vertices = part == null ? all : parts.get(part);
        if (vertices == null) return;
        for (Vertex v : vertices) {
            buffer.vertex(pose.pose(), v.point[0], v.point[1], v.point[2]).color(-1)
                    .uv(v.uv[0], v.uv[1]).overlayCoords(overlay).uv2(light)
                    .normal(pose.normal(), v.normal[0], v.normal[1], v.normal[2]).endVertex();
        }
    }
}
